# Email notifications

Successful registration queues a welcome email for the new user. Successful shipment
creation queues a confirmation for the authenticated sender with a snapshot of the
receiver, pickup and delivery addresses, parcel weights/descriptions/fragility and
public tracking link. Failed registration, failed validation and rolled-back
transactions must not queue a success notification. Passwords are never passed to
the notification service. Welcome emails are notifications, not address verification.

## Real delivery with Gmail

No separate SMTP subscription or custom domain is needed for an eligible personal
Gmail account. Enable Google two-step verification and create an application password:
https://support.google.com/accounts/answer/185833
https://myaccount.google.com/apppasswords

Set these environment variables in the backend run configuration (IntelliJ: Run →
Edit Configurations → Environment variables) or in the deployment secret settings:

| Variable | Value |
| --- | --- |
| `SPRING_PROFILES_ACTIVE` | `mail` |
| `MAIL_USERNAME` | Your complete Gmail address |
| `MAIL_PASSWORD` | The generated application password, not your Google password |
| `FRONTEND_BASE_URL` | Frontend URL recipients can open, e.g. `https://parcel.example` |

The `mail` profile defaults to `smtp.gmail.com:587`, authenticated SMTP with required
STARTTLS and server identity checks. `MAIL_FROM` defaults to `MAIL_USERNAME`, so the
sender matches the account. For another SMTP provider override `MAIL_HOST`,
`MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, and the verified `MAIL_FROM` address.
This profile expects STARTTLS, normally port 587; port 465 requires a separate SSL
configuration. Outlook password authentication is not interchangeable with Gmail;
this guide does not claim that a Microsoft account works with a normal password.

Never commit credentials or paste them into chat. Do not put these secrets in the
frontend. Some Google accounts do not offer app passwords; follow the linked Google
account documentation. For a deployed service a separate application mailbox is
preferable to a personal mailbox. Google sending limits still apply.

If you test while the frontend runs only on your own PC, you may explicitly set
`FRONTEND_BASE_URL=http://localhost:4200`. The real email is delivered, but that link
opens only on the PC running the frontend. A publicly accessible frontend URL is
needed for links other recipients can use.

Without the `mail` profile, delivery is disabled by default (`MAIL_ENABLED=false`).
Operations still create pending rows. Enabling delivery also processes existing
pending rows, so use a separate development database and inspect the queue first.
The application never silently pretends a real email was delivered.

## Transaction and retry behavior

Migration `V6__create_email_outbox.sql` adds the delivery queue; old migrations are
unchanged. The user/shipment and its email snapshot are inserted in the same database
transaction. A scheduler checks for committed pending messages every ten seconds,
processing at most ten messages per tick in separate transactions. No SMTP operation
runs inside the registration or shipment HTTP request.

A row lock with `FOR UPDATE SKIP LOCKED` prevents simultaneous workers selecting the
same message. The SMTP call has bounded connect/read/write timeouts. Failed attempts
are retried with increasing delays (1, 2, 4, 8 minutes, maximum five attempts total).
Exhausted messages remain in the queue for inspection. SMTP errors never roll back an
already committed user or shipment. A successful send means the SMTP server accepted
the message; it does not prove inbox delivery or that it avoided the spam folder.

Delivery is at least once: a crash after SMTP acceptance but before the sent marker
commits can cause a duplicate. Plain SMTP cannot guarantee exactly-once delivery.
Messages are UTF-8 plain text, so user input is never interpreted as HTML. Logs
contain the queue ID and failure class, not recipients, message content or SMTP
credentials. Queue rows contain personal data, so keep database access restricted
and define a retention policy before using it with real customers.

Useful local administration queries (not public API endpoints):

```sql
SELECT id, attempts, created_at, next_attempt_at, sent_at
FROM email_outbox ORDER BY id DESC;

-- Retry one exhausted message after fixing the cause; replace :id in your SQL client.
UPDATE email_outbox SET attempts = 0, next_attempt_at = CURRENT_TIMESTAMP
WHERE id = :id AND sent_at IS NULL AND attempts = 5;
```

## Verification

The tests cover UTF-8 message content and recipient selection, successful dispatch,
SMTP failure, delayed retries, exhaustion, SMTP recovery, transactional rollback,
duplicate registration, private tracking links and concurrent worker exclusion.
The PostgreSQL integration tests use a mocked SMTP transport so CI never sends real
emails. Real Gmail acceptance still needs a local smoke test with your credentials:
register a new test user, inspect the received welcome email, submit a shipment and
inspect its confirmation and tracking link. Check the spam folder as well.
