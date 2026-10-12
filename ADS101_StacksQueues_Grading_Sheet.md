# Assignment: Stacks and Queues — Grading Sheet

> **Confidential: for instructors and markers only.** Do not give students this sheet, `MarkerTests.java` or anything in `solution/`.

**Total:** 50 marks: 38 from automated tests, 12 marked by hand · **Time:** about 10 minutes per submission

## How to use this sheet

- **Automated marks (38).** `MarkerTests.java` runs 26 tests and prints PASS or FAIL for each, with a reason for every failure. Use these scores as they are, apart from the adjustments described below (the Part 3 re-run, the deductions and the judgment calls).
- **Hand marks (12).** M1 and M2 check that the data structures are built the required way, and M3 checks code quality. The rule-check warnings at the end of the `MarkerTests` output point to the lines worth reading.
- **Accept equivalent code.** Any correct code that follows the rules earns full marks. Exception messages are never checked, only exception types.
- **Half marks are allowed.** Be consistent across students. If you are unsure, note the case and ask the instructor.

## Files

| File | Use |
|:--|:--|
| `solution/MarkerTests.java` | The automated tests (38 marks). Never give it to students. |
| `solution/LinkedStack.java`, `solution/CircularQueue.java`, `solution/StackApps.java` | The reference solution. The stack and queue files are also used for the Part 3 re-run (step 3). |
| `solution/Node.java` | Identical to the starter's `Node.java`. Needed to compile. |
| `ADS101_StacksQueues_Solution.md` | The reference solution in one readable file, with a one-line summary of each method. |
| `starter/` | What students received, including `SampleTests.java` (14 checks). |

## Marking one submission

1. **Set up.** In an empty folder, put `Node.java` and `MarkerTests.java` from `solution/`, and the student's `LinkedStack.java`, `CircularQueue.java` and `StackApps.java`.

2. **Run the tests.**

   ```bash
   javac *.java
   java MarkerTests
   ```

   A correct submission takes under a second. A test that is still running after 3 seconds (an infinite loop) scores 0, and each one can add up to 13 seconds to the run. `MarkerTests` re-runs itself in a second JVM with a 256 MB heap, so a runaway loop fails quickly instead of slowing down later tests; you do not need to do anything about this. Copy the subtotals onto the score sheet.

3. **Part 3 re-run, only if needed.** If at least one S or Q test failed **and** at least one B or R test failed, copy the reference `LinkedStack.java` and `CircularQueue.java` over the student's, then compile and run again. Use the **higher** of the two Part 3 subtotals. This stops a bug in Part 1 or Part 2 from also costing Part 3 marks. (Skip the re-run if the student's `StackApps.java` does not compile against the reference classes.)

4. **Mark M1, M2 and M3 by hand** using the rubric below. Confirm each rule-check warning by reading the line it points to.

5. **Apply any deductions** and fill in the score sheet. Paste the FAIL lines into the student's feedback.

**Output for the reference solution:** every test passes, `AUTOMATED TOTAL: 38 / 38`, and `Rule checks` reports `none`.

### If the submission does not compile

- Make the **smallest fix** that lets it compile, for example a missing brace or semicolon, a misspelled method name, a changed signature or a stray `package` line. Deduct **1 mark per fix, at most 3**.
- If a method cannot be fixed in a minute or two, replace its body with `throw new UnsupportedOperationException();`. There is no extra deduction; that method's tests simply fail.
- List every fix in the feedback.

## Rubric

### Part 1: `LinkedStack` (15 marks)

| ID | Marks | What it checks |
|:--|:--:|:--|
| S1 | 3 | `pop()` returns values in LIFO order, including when pushes and pops are mixed |
| S2 | 2 | `peek()` returns the top value without removing it |
| S3 | 1 | A new stack is empty: `isEmpty()` is true and `size()` is 0 |
| S4 | 2 | `size()` and `isEmpty()` follow pushes and pops, including after the stack is emptied and reused |
| S5 | 1 | `pop()` on an empty stack (new, and emptied) throws `NoSuchElementException` |
| S6 | 1 | `peek()` on an empty stack (new, and emptied) throws `NoSuchElementException` |
| S7 | 2 | 20,000 random pushes and pops (the stack grows to thousands of elements) match a reference stack |
| M1 | 3 | **By hand:** a linked list with every operation O(1) (below) |

**M1 (3 marks).** Start from 3.

- −2 if `push` or `pop` walks the list (the top is kept at the tail).
- −1 if `size()` or `isEmpty()` walks the list instead of using `size` or `top`.
- M1 is 0 if the stack is not a linked list of `Node`s (for example, an `int` array).

### Part 2: `CircularQueue` (20 marks)

| ID | Marks | What it checks |
|:--|:--:|:--|
| Q1 | 3 | `dequeue()` returns values in FIFO order (capacity 10, nothing wraps around) |
| Q2 | 2 | `peek()` returns the front value without removing it |
| Q3 | 1 | A new queue: `isEmpty()` true, `isFull()` false, `size()` 0 |
| Q4 | 1 | `size()`, `isEmpty()` and `isFull()` follow enqueues and dequeues up to full and back to empty |
| Q5 | 3 | FIFO order is kept when the queue wraps around the end of the array: a capacity-4 example, then 13 laps of a capacity-3 array. The queue is never full here, so an `isFull()` bug cannot fail this test. |
| Q6 | 1 | `dequeue()` on an empty queue (new, and emptied) throws `NoSuchElementException` |
| Q7 | 1 | `peek()` on an empty queue (new, and emptied) throws `NoSuchElementException` |
| Q8 | 1 | `enqueue()` on a full queue throws `IllegalStateException` |
| Q9 | 1 | A failed `enqueue()` leaves the queue unchanged (same size, same order) |
| Q10 | 1 | The constructor throws `IllegalArgumentException` for capacities 0 and −5, and accepts capacity 1 |
| Q11 | 1 | Random enqueues and dequeues (capacities 2, 3, 5 and 8; 5,000 steps each) match a reference queue |
| M2 | 4 | **By hand:** a circular array with every operation O(1) (below) |

**M2 (4 marks).** Start from 4.

- −2 for each method that loops or shifts elements, for example a `dequeue` that moves every element one place left.
- M2 is 0 if the elements are not stored in `data` (for example, in a linked list).
- Do **not** deduct here for a missing or wrong `%`. That is a correctness bug, and Q5 and Q11 already catch it.

### Part 3: `StackApps` (10 marks)

| ID | Marks | What it checks |
|:--|:--:|:--|
| B1 | 1 | `toBinary(0)` returns `"0"` |
| B2 | 2 | `toBinary` of 1, 2, 5, 6, 13 and 255 |
| B3 | 1 | `toBinary` of every n from 1 to 5000, and of 65536, 1000000, 123456789 and `Integer.MAX_VALUE` |
| B4 | 1 | `toBinary(-1)` and `toBinary(-100)` throw `IllegalArgumentException` |
| R1 | 2 | `reverse` turns 1 2 3 4 into 4 3 2 1 |
| R2 | 1 | `reverse` leaves an empty queue and a one-element queue unchanged |
| R3 | 1 | `reverse` works on a full queue whose elements wrap around the array |
| R4 | 1 | `reverse` works with negatives and duplicates, and reversing twice restores the original order |

**Part 3 rule (check by reading the code).** Each method must use a `LinkedStack`.

- A method that passes its tests without a `LinkedStack` (for example, by prepending digits to a `String`, by recursion, or with a `java.util` collection) keeps at most half its marks: 2½ of 5.
- A `toBinary` that relies on `Integer.toBinaryString`, `Integer.toString(n, 2)` or `String.format` scores 0 for B1–B4.

The rule check warns when `StackApps.java` creates fewer than two `LinkedStack`s or calls a library conversion.

### Code quality: M3 (5 marks)

| Marks | Criterion |
|:--:|:--|
| 2 | **Readable:** meaningful names and consistent indentation. Give 1 if one of these is weak, 0 if the code is hard to follow. |
| 2 | **Commented:** name and student number at the top of each file (1); short comments where the code is not obvious, such as the wrap-around (1). A comment on every line is not required. |
| 1 | **Tidy:** no leftover debugging output (the rule check flags `System.out`), commented-out code or unused variables. |

## Deductions

| Situation | Effect |
|:--|:--|
| Each fix the marker makes so that the code compiles | −1 (at most −3) |
| A Part 1 or Part 2 class built on a `java.util` collection (Rule 2) | That Part scores 0: tests and M1 or M2 |
| A Part 3 method without a `LinkedStack` (Rule 4) | That method keeps at most 2½ of 5 |
| `toBinary` relies on a library conversion | 0 for B1–B4 |
| Late submission | Course policy |

## Judgment calls

- **Wrong exception type.** If the code checks for the error on purpose but throws a different exception (for example `throw new RuntimeException("empty")`), give half of that test's marks. An accidental exception, such as a `NullPointerException` from `top.data` or an `ArrayIndexOutOfBoundsException`, earns nothing. The failure line names the exception and the line of code, so this takes seconds to check.
- **One bug, several failures.** A single bug can fail several tests; for example, `isFull()` off by one fails Q4, Q8, Q9 and Q11. Keep the automated scores as they are. The Part 3 re-run is the only exception.
- **TIMEOUT or OutOfMemoryError.** Both mean an infinite loop. The test scores 0. The failure line usually names the method and line; mention it in the feedback.
- **Rule-check warnings are hints, not penalties.** Comment lines are skipped, but always read the line before deducting.

## Common mistakes

Each row was checked by seeding the bug into the reference solution and running `MarkerTests`.

| Mistake | Fails |
|:--|:--|
| `pop()` forgets `size--` | S4 |
| `pop()` has no empty check, so it throws `NullPointerException` | S5 |
| `peek()` removes the top value | S2 |
| `pop()` deliberately throws `RuntimeException` instead of `NoSuchElementException` | S5 (give half: 0.5) |
| The top of the stack is kept at the tail, so `push` and `pop` walk the list | No test; M1 −2 (flagged as a loop) |
| The stack wraps an `ArrayDeque` | No test; Rule 2 (flagged as `java.util`) |
| `enqueue` writes to `front + count` without `% data.length` | Q5, Q11 |
| `dequeue` does `front++` without wrapping | Q5, Q11 |
| `isFull()` compares `count` with `data.length - 1` | Q4, Q8, Q9, Q11 |
| `enqueue` on a full queue overwrites an element instead of throwing | Q8, Q9 |
| `enqueue` increases `count` before it throws | Q9 |
| No capacity check in the constructor | Q10 |
| The constructor rejects capacity 1 (`capacity <= 1`) | Q10 |
| `size()` returns the capacity | Q3, Q4 |
| `dequeue` shifts every element left | No test; M2 −2 (flagged as a loop) |
| `toBinary(0)` returns `""` | B1 |
| `toBinary` appends `n % 2` directly, with no stack, so the bits come out reversed | B2, B3 |
| `toBinary` prepends digits to a `String`, with no stack | No test; Part 3 rule (flagged) |
| `toBinary` forgets `n = n / 2`, so it loops forever | B2, B3 (TIMEOUT or OutOfMemoryError) |
| `toBinary` has no check for negative `n` | B4 |
| `toBinary` calls `Integer.toBinaryString` | No test; 0 for B1–B4 (flagged) |
| `reverse` uses `peek()` instead of `dequeue()`, so it loops forever | R1–R4 |
| `reverse` assigns a new queue to `q`, so the caller's queue ends up empty | R1–R4 |
| `reverse` does nothing | R1, R3, R4 |

Queue bugs such as a missing `%` also make R1–R4 fail on the first run, because `reverse` uses the student's queue. The Part 3 re-run takes care of that.

## What a correct solution looks like

The full code is in `solution/`. These are the lines to look for:

```java
// LinkedStack: the top of the stack is the head of the list
public void push(int x) {
    top = new Node(x, top);
    size++;
}

public int pop() {
    if (isEmpty()) throw new NoSuchElementException("pop() on an empty stack");
    int value = top.data;
    top = top.next;
    size--;
    return value;
}

// CircularQueue: check first, then write at (front + count) and advance front, both modulo the capacity
public void enqueue(int x) {
    if (isFull()) throw new IllegalStateException("enqueue() on a full queue");
    data[(front + count) % data.length] = x;
    count++;
}

public int dequeue() {
    if (isEmpty()) throw new NoSuchElementException("dequeue() on an empty queue");
    int value = data[front];
    front = (front + 1) % data.length;
    count--;
    return value;
}

// StackApps.toBinary: reject n < 0, return "0" for 0, push n % 2 while dividing n by 2,
//                     then pop every bit into a StringBuilder.
// StackApps.reverse:  dequeue everything onto a LinkedStack, then pop everything back into q.
```

**Also accept:**

- `isEmpty()` written as `top == null` or as `size == 0`;
- wrapping with an `if` instead of `%`, as in `front++; if (front == data.length) front = 0;`;
- an extra `back` index, as long as it stays consistent with `front` and `count` and everything is still O(1);
- `toBinary` with a do-while loop (which handles 0 without a special case), or building the result with `+=`;
- any exception message, or none.

## Score sheet

**Student:** ______________________ · **Student number:** ______________ · **Marker:** ______________

| Item | Out of | Score |
|:--|:--:|:--:|
| Part 1 tests (S1–S7) | 12 | |
| M1: linked list, O(1) | 3 | |
| Part 2 tests (Q1–Q11) | 16 | |
| M2: circular array, O(1) | 4 | |
| Part 3 tests (B1–B4, R1–R4) · re-run used? ☐ yes · Part 3 rule applied? ☐ yes | 10 | |
| M3: code quality | 5 | |
| Deductions (compile fixes, Rule 2, late) | | − |
| **Total** | **50** | |

**Feedback:** the FAIL lines from `MarkerTests`, one sentence on each hand-marked item that lost marks, and any compile fixes you made.

## Marking many submissions (optional)

If each student's files are in their own folder under `submissions/`, this bash loop runs the tests for everyone and saves each report as `marker_output.txt` in the student's folder:

```bash
# Run from the folder that contains solution/ and submissions/
for dir in submissions/*/; do
  rm -rf work && mkdir work
  cp solution/Node.java solution/MarkerTests.java work/
  cp "$dir"LinkedStack.java "$dir"CircularQueue.java "$dir"StackApps.java work/
  (cd work && javac *.java && java MarkerTests) > "${dir}marker_output.txt" 2>&1
  echo "$dir $(grep 'AUTOMATED TOTAL' "${dir}marker_output.txt" || echo 'did not compile')"
done
```

Then do steps 3 to 5 for each student, using their `marker_output.txt`.
