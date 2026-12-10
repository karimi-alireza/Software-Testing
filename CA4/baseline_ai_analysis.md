# Baseline EP, BVA, and FSM Analysis

This analysis describes the current implementation rather than an independent business specification. Assume other inputs are valid in each row. Price calculation is also callable without registration validation.

## Equivalence Partitioning and Boundary Value Analysis

| Input or condition | Equivalence partitions and expected behavior | Representative boundary values |
|---|---|---|
| Capacity | Less than 1: constructor throws; 1 or greater: accepted | -1, 0, 1, 2 |
| Base price | Negative: constructor throws; zero or positive: accepted | -1, 0, 1 |
| Participant ID | `null`: constructor throws; blank after trimming: rejected; nonblank, previously unseen ID: accepted; existing ID: `ALREADY_PROCESSED` | `null`, empty string, whitespace, `a`, ` a ` followed by `a` |
| Age | Below 16 or above 100: rejected; 16 through 100: accepted | 15, 16, 17, 99, 100, 101 |
| Completed courses | Negative: rejected; zero: 5% base discount; positive: 15% base discount | -1, 0, 1 |
| Blacklist flag | `true`: rejected; `false`: validation continues | `false`, `true` |
| Course prerequisite | Satisfied for a non-advanced course, a passed placement test, or a scholarship waiver; otherwise rejected | Combinations of advanced course, test result, and scholarship waiver |
| Scholarship percentage | Outside 0–100: rejected; 0–100 inclusive: accepted | -1, 0, 1, 99, 100, 101 |
| Loyalty discount | Adds 10 percentage points when completed courses > 0, the placement test is passed, and age <= 30 or the participant has a scholarship; total discount is capped at 100% | Ages 29, 30, 31; completed courses 0 and 1; final discount 99% and 100% |
| Active capacity | Fewer active records than capacity: payment required; otherwise: waitlisted. Pending, enrolled, and locked records count as active | Capacity - 1, capacity, capacity + 1 active records |
| Failed payments | First and second failures: `FAILED`; third and subsequent failures: `LOCKED` | 0, 1, 2, 3, 4 failures |
| Lock expiry | Before `lockedUntil`: remains locked; at or after `lockedUntil`: payment attempt is processed | `lockedUntil - 1`, `lockedUntil`, `lockedUntil + 1` |
| Payable amount | Base price minus integer-truncated `(base price * discount / 100)` | Prices 0, 1, 99, 100, 101; discounts 0% and 100% |

Validation checks ID, age, blacklist, history, prerequisite, then scholarship percentage; only the first failure is recorded. The price calculation uses `long` multiplication, which can overflow for sufficiently large prices.

## Enrollment State Machine

The practical initial state is **no record**. Although `NEW` exists in the enum, the implementation never assigns it to a record.

| Current state | Event and guard | Next state and result |
|---|---|---|
| No record | Register invalid participant | `REJECTED`; return `REJECTED` |
| No record | Register valid participant with capacity available | `PENDING_PAYMENT`; return `PAYMENT_REQUIRED` |
| No record | Register valid participant at full capacity | `WAITLISTED`; return `WAITLISTED` |
| Any existing record | Register again with the same ID | Unchanged; return `ALREADY_PROCESSED` |
| `PENDING_PAYMENT` | Accepted payment | `ENROLLED`; return `PAID` |
| `PENDING_PAYMENT` | Failed payment with fewer than 3 total failures | `PENDING_PAYMENT`; return `FAILED` |
| `PENDING_PAYMENT` | Failed payment with at least 3 total failures | `LOCKED`; return `LOCKED` and set expiry 15 minutes later |
| `LOCKED` | Payment before lock expiry | `LOCKED`; return `LOCKED` |
| `LOCKED` | Payment at or after lock expiry | Unlock to `PENDING_PAYMENT`, then process payment: success leads to `ENROLLED`, failure immediately returns to `LOCKED` |
| `ENROLLED` | Cancel | `CANCELLED`; return `REFUNDED` and promote the first waitlisted participant to `PENDING_PAYMENT` |
| `PENDING_PAYMENT` or `WAITLISTED` | Cancel | `CANCELLED`; return `CANCELLED` and remove the participant from the waitlist if present |
| `LOCKED`, `CANCELLED`, `REJECTED`, or no record | Cancel | Unchanged; return `NOT_CANCELLABLE` |
| `WAITLISTED`, `ENROLLED`, `CANCELLED`, `REJECTED`, or no record | Pay | Unchanged; return `NOT_PAYABLE` |

In the current implementation, cancelling a pending payment frees capacity without promoting anyone from the waitlist. Unlocking does not reset the failure count; only successful payment does. The stored lock expiry is also retained after successful payment. These are implementation observations, not assertions about intended business rules.
