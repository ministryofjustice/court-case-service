# How the hearing replay works

## The big picture
Court Case Service (CCS) stores hearings. Court Case Matcher (the matcher) is a separate service that normally receives hearing messages from the courts' systems, tries to match each defendant to a probation record, and saves the result back to CCS.

This endpoint reverses part of that flow. It takes hearings CCS already holds and rebuilds the message the courts would originally have sent. It then drops those messages onto the matcher's queue, so the matcher processes them as if they had just arrived.

Think of it as photocopying a letter from the archive and putting it back in the post room's inbox.

### Step 1: The front door (the controller)
The caller sends POST /hearing/replay/matcher with three inputs:

• courtId: the court's code

• dateFrom and dateTo: a date range, as plain dates like 2024-01-31

The controller does no work itself. It passes those three values to ReplayHearingsToMatcherService and returns whatever comes back. The result is a summary report.

### Step 2: Sanity checks and finding the queue

The service first makes two preparations:

1. Date check. If dateFrom is after dateTo, it rejects the request with a conflict error.

2. Finding the queue. It looks up the queue registered under the name courtcasesqueue. This is the queue the matcher listens to. If the queue isn't configured in the environment, it stops with a "fatal error" message rather than silently doing nothing.

### Step 3: Finding the hearings

It asks the database for every non-deleted hearing at that court that has at least one hearing day inside the date range. The query is a join between hearings and hearing days, with distinct so a hearing spanning several days is only returned once.

The whole operation runs as a read-only transaction. Nothing in CCS's own database is changed by the replay itself.

### Step 4: Handling each hearing, one at a time

Each stored hearing is converted into a flat "view" of itself, with defendants, offences, pleas, verdicts and hearing days all gathered in one place. Then the service branches on where the hearing originally came from:

• Common Platform hearings (the Crown and magistrates' case system): one message is built per hearing, containing all its defendants.

• Libra hearings (the older magistrates' system): one message is built per defendant. Libra's original format only ever carried one defendant per message, so the replay copies that.

Safety net

Rebuilding a message can fail if the stored data has gaps, for example a missing court room or no hearing days. If that happens to one hearing, the service:

• logs an error naming the hearing and case,

• counts it as skipped,

• carries on with the next hearing.

Without this, one bad record would abort the whole batch.

### Step 5: Rebuilding the message

This is the core of the work. The matcher expects messages in the exact shape the courts originally sent, so the service recreates that shape.

#### The envelope

Every message is wrapped in an envelope that mimics a notification from Amazon's SNS (the broadcast system that normally sits in front of the queue). It contains:

• a fresh message ID and the current timestamp,

• a placeholder topic name, reconstructed-by-court-case-service,

• message attributes, which are labels the matcher reads first to decide how to handle the message. They are the event type, the message type (COMMON_PLATFORM_HEARING or LIBRA_COURT_CASE), and the hearing event type (usually the stored value, otherwise ConfirmedOrUpdated).

The real content is serialised to JSON text and placed inside the envelope as a string. This is how SNS does it too.

#### Common Platform content

The content is a nested structure of hearing, court centre, hearing days, prosecution case, defendants and offences. Several details need care:

• Fabricated IDs. The original system's court centre ID and room ID aren't stored in CCS, but the matcher requires them. The service generates stable stand-in IDs from the court code or room. They are built from a hash, so the same input always gives the same ID.

• Court code. It is padded or trimmed to five characters, which is the form the matcher expects.

• People versus organisations. Individuals get a "person defendant" block with name, date of birth, gender, address and phone numbers. Companies get a "legal entity" block with just a name.

• Fallbacks. Where the matcher insists on a value that is blank in storage, the service substitutes UNKNOWN. This applies to the last name, address line 1, offence title and offence wording. Gender defaults to N.

• Offences. Each offence carries its legislation, code, listing number, plea, verdict and judicial results when it has them.

• Hard-coded values. The jurisdiction is always CROWN and the "is youth" flag is always false.

### Libra content

Libra messages are flatter: case number, court code and room, session start time, one defendant's details and their offences. One difference matters. Libra dates of birth must be written dd/MM/yyyy, which is how the matcher reads them. Without that, every Libra replay would fail.

### Step 6: Posting to the queue

The finished message text is sent to the matcher's queue with a standard SQS sendMessage call. The service counts each send as either a Common Platform event or a Libra event.

### Step 7: What the matcher does with it

The matcher can't tell the message apart from a real one:

1. It reads the envelope and checks the message type label.

2.It parses the inner content for the matching format and validates the required fields. Failures here are logged and the message ends up in the dead-letter queue.

3. For Common Platform, it keeps the hearing only if it has at least one defendant.

. It then runs its normal processing, which includes matching to probation records and updating CCS.

That final step is the point of the replay. The matcher re-evaluates those hearings and rewrites its results.

### Step 8: The report

The caller gets back a summary:

• court and date range requested,

• how many hearings were found,

• how many Common Platform and Libra events were sent, and the total,

• how many hearings were skipped for missing data.

#### Things worth knowing

• Reconstruction, not original. These are rebuilt messages. Some details are stand-ins, such as the generated IDs and CROWN.

• Queue type. If the deployed queue is FIFO, sends need a message group ID. The code doesn't set one yet.

• Same queue. The deployed environment must point both services at the same queue.