import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.NoSuchElementException;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Automated marking tests for the Stacks and Queues assignment.
 * They award 38 of the 50 marks; the other 12 are marked by hand
 * (see the grading sheet).
 *
 * MARKERS ONLY: do not give this file to students.
 *
 * Put this file in a folder with Node.java and the student's LinkedStack.java,
 * CircularQueue.java and StackApps.java, then run:
 *
 *     javac *.java
 *     java MarkerTests
 *
 * A test earns its marks only if every check in it passes. It earns 0 if a
 * check fails, if it throws an unexpected exception, or if it is still
 * running after 3 seconds (almost always an infinite loop). The random tests
 * use fixed seeds, so every student gets exactly the same tests.
 *
 * The program re-runs itself in a second JVM with a 256 MB heap, so that an
 * infinite loop that keeps allocating memory fails within seconds instead of
 * slowing down the tests that come after it.
 */
public class MarkerTests {

    private static final long TIME_LIMIT_MS = 3000;   // per test
    private static final long GRACE_MS = 10000;       // extra wait for a timed-out test to stop

    private static int partScore, partMax, totalScore, totalMax;

    public static void main(String[] args) throws InterruptedException {
        if (args.length == 0 && Runtime.getRuntime().maxMemory() > 512L * 1024 * 1024) {
            rerunWithSmallHeap();   // returns only if a second JVM could not be started
        }

        System.out.println("Stacks and Queues: automated marking tests");
        stackTests();
        queueTests();
        binaryTests();
        reverseTests();

        System.out.println();
        System.out.println("AUTOMATED TOTAL: " + totalScore + " / " + totalMax);
        System.out.println("Now mark M1-M3 by hand (12 marks) using the grading sheet.");
        ruleChecks();
        System.exit(0);   // also stops any test that is still stuck in an infinite loop
    }

    // ------------------------------------------------------------------
    // Part 1: LinkedStack (12 marks)
    // ------------------------------------------------------------------

    private static void stackTests() {
        startPart("Part 1: LinkedStack");

        test("S1", 3, "pop() returns values in LIFO order", () -> {
            LinkedStack s = new LinkedStack();
            s.push(10);
            s.push(20);
            s.push(30);
            checkEquals(30, s.pop(), "1st pop() after push 10, 20, 30");
            checkEquals(20, s.pop(), "2nd pop()");
            checkEquals(10, s.pop(), "3rd pop()");
            s.push(1);
            s.push(2);
            checkEquals(2, s.pop(), "pop() after push 1, 2");
            s.push(3);
            checkEquals(3, s.pop(), "pop() after push 3");
            checkEquals(1, s.pop(), "last pop()");
        });

        test("S2", 2, "peek() returns the top value without removing it", () -> {
            LinkedStack s = new LinkedStack();
            s.push(4);
            s.push(-7);
            checkEquals(-7, s.peek(), "peek() after push 4, -7");
            checkEquals(-7, s.peek(), "2nd peek() (peek must not remove)");
            checkEquals(-7, s.pop(), "pop() after two peeks");
            checkEquals(4, s.peek(), "peek() after that pop()");
        });

        test("S3", 1, "a new stack is empty: isEmpty() is true, size() is 0", () -> {
            LinkedStack s = new LinkedStack();
            checkTrue(s.isEmpty(), "isEmpty() on a new stack should be true");
            checkEquals(0, s.size(), "size() of a new stack");
        });

        test("S4", 2, "size() and isEmpty() follow pushes and pops", () -> {
            LinkedStack s = new LinkedStack();
            for (int i = 1; i <= 5; i++) {
                s.push(i * 11);
            }
            checkEquals(5, s.size(), "size() after 5 pushes");
            checkTrue(!s.isEmpty(), "isEmpty() after 5 pushes should be false");
            s.pop();
            s.pop();
            checkEquals(3, s.size(), "size() after 5 pushes and 2 pops");
            s.pop();
            s.pop();
            s.pop();
            checkEquals(0, s.size(), "size() after popping everything");
            checkTrue(s.isEmpty(), "isEmpty() after popping everything should be true");
            s.push(99);
            checkEquals(1, s.size(), "size() after pushing onto the emptied stack");
            checkTrue(!s.isEmpty(), "isEmpty() after pushing onto the emptied stack should be false");
        });

        test("S5", 1, "pop() on an empty stack throws NoSuchElementException", () -> {
            LinkedStack s = new LinkedStack();
            checkThrows(NoSuchElementException.class, () -> s.pop(), "pop() on a new stack");
            s.push(1);
            s.pop();
            checkThrows(NoSuchElementException.class, () -> s.pop(), "pop() on an emptied stack");
        });

        test("S6", 1, "peek() on an empty stack throws NoSuchElementException", () -> {
            LinkedStack s = new LinkedStack();
            checkThrows(NoSuchElementException.class, () -> s.peek(), "peek() on a new stack");
            s.push(1);
            s.pop();
            checkThrows(NoSuchElementException.class, () -> s.peek(), "peek() on an emptied stack");
        });

        test("S7", 2, "20,000 random pushes and pops match a reference stack", () -> {
            Random random = new Random(225);
            LinkedStack s = new LinkedStack();
            ArrayDeque<Integer> expected = new ArrayDeque<>();   // used as a stack
            for (int i = 1; i <= 20000; i++) {
                int pushPercent = (i <= 10000) ? 70 : 30;        // grow to thousands, then shrink
                if (expected.isEmpty() || random.nextInt(100) < pushPercent) {
                    int x = random.nextInt(2001) - 1000;
                    s.push(x);
                    expected.push(x);
                } else {
                    checkEquals(expected.pop(), s.pop(), "pop() at operation " + i);
                }
            }
            while (!expected.isEmpty()) {
                checkEquals(expected.pop(), s.pop(), "pop() while emptying the stack");
            }
        });

        endPart();
    }

    // ------------------------------------------------------------------
    // Part 2: CircularQueue (16 marks)
    // ------------------------------------------------------------------

    private static void queueTests() {
        startPart("Part 2: CircularQueue");

        test("Q1", 3, "dequeue() returns values in FIFO order", () -> {
            CircularQueue q = new CircularQueue(10);   // big enough that nothing wraps around
            q.enqueue(10);
            q.enqueue(20);
            q.enqueue(30);
            checkEquals(10, q.dequeue(), "1st dequeue() after enqueue 10, 20, 30");
            checkEquals(20, q.dequeue(), "2nd dequeue()");
            checkEquals(30, q.dequeue(), "3rd dequeue()");
            q.enqueue(1);
            q.enqueue(2);
            checkEquals(1, q.dequeue(), "dequeue() after enqueue 1, 2");
            q.enqueue(3);
            checkEquals(2, q.dequeue(), "dequeue() after enqueue 3");
            checkEquals(3, q.dequeue(), "last dequeue()");
        });

        test("Q2", 2, "peek() returns the front value without removing it", () -> {
            CircularQueue q = new CircularQueue(10);
            q.enqueue(4);
            q.enqueue(-7);
            checkEquals(4, q.peek(), "peek() after enqueue 4, -7");
            checkEquals(4, q.peek(), "2nd peek() (peek must not remove)");
            checkEquals(4, q.dequeue(), "dequeue() after two peeks");
            checkEquals(-7, q.peek(), "peek() after that dequeue()");
        });

        test("Q3", 1, "a new queue: isEmpty() true, isFull() false, size() 0", () -> {
            CircularQueue q = new CircularQueue(3);
            checkTrue(q.isEmpty(), "isEmpty() on a new queue should be true");
            checkTrue(!q.isFull(), "isFull() on a new queue should be false");
            checkEquals(0, q.size(), "size() of a new queue");
        });

        test("Q4", 1, "size(), isEmpty() and isFull() follow enqueues and dequeues", () -> {
            CircularQueue q = new CircularQueue(4);
            q.enqueue(1);
            q.enqueue(2);
            checkEquals(2, q.size(), "size() after 2 enqueues (capacity 4)");
            checkTrue(!q.isEmpty(), "isEmpty() with 2 of 4 slots used should be false");
            checkTrue(!q.isFull(), "isFull() with 2 of 4 slots used should be false");
            q.enqueue(3);
            q.enqueue(4);
            checkEquals(4, q.size(), "size() after 4 enqueues (capacity 4)");
            checkTrue(q.isFull(), "isFull() with 4 of 4 slots used should be true");
            q.dequeue();
            checkEquals(3, q.size(), "size() after one dequeue from the full queue");
            checkTrue(!q.isFull(), "isFull() after one dequeue from the full queue should be false");
            q.dequeue();
            q.dequeue();
            q.dequeue();
            checkEquals(0, q.size(), "size() after dequeuing everything");
            checkTrue(q.isEmpty(), "isEmpty() after dequeuing everything should be true");
        });

        test("Q5", 3, "FIFO order is kept when the queue wraps around the array", () -> {
            // The queue never becomes full here, so a bug in isFull() cannot fail this test.
            // Capacity 4: after two dequeues, enqueue(4) goes into index 3 and enqueue(5) into index 0.
            CircularQueue q = new CircularQueue(4);
            q.enqueue(1);
            q.enqueue(2);
            q.enqueue(3);
            checkEquals(1, q.dequeue(), "1st dequeue() after enqueue 1, 2, 3");
            checkEquals(2, q.dequeue(), "2nd dequeue()");
            q.enqueue(4);
            q.enqueue(5);   // must wrap around into index 0
            for (int i = 3; i <= 5; i++) {
                checkEquals(i, q.dequeue(), "dequeue() after enqueue(5) wrapped around to index 0");
            }
            // 13 laps around a capacity-3 array, with 1 or 2 elements in the queue.
            CircularQueue r = new CircularQueue(3);
            r.enqueue(1);
            for (int i = 2; i <= 40; i++) {
                r.enqueue(i);
                checkEquals(i - 1, r.dequeue(), "dequeue() while lapping a capacity-3 array");
            }
            checkEquals(40, r.dequeue(), "last dequeue() of the lapping test");
        });

        test("Q6", 1, "dequeue() on an empty queue throws NoSuchElementException", () -> {
            CircularQueue q = new CircularQueue(2);
            checkThrows(NoSuchElementException.class, () -> q.dequeue(), "dequeue() on a new queue");
            q.enqueue(1);
            q.dequeue();
            checkThrows(NoSuchElementException.class, () -> q.dequeue(), "dequeue() on an emptied queue");
        });

        test("Q7", 1, "peek() on an empty queue throws NoSuchElementException", () -> {
            CircularQueue q = new CircularQueue(2);
            checkThrows(NoSuchElementException.class, () -> q.peek(), "peek() on a new queue");
            q.enqueue(1);
            q.dequeue();
            checkThrows(NoSuchElementException.class, () -> q.peek(), "peek() on an emptied queue");
        });

        test("Q8", 1, "enqueue() on a full queue throws IllegalStateException", () -> {
            CircularQueue q = new CircularQueue(3);
            q.enqueue(1);
            q.enqueue(2);
            q.enqueue(3);
            checkThrows(IllegalStateException.class, () -> q.enqueue(4), "enqueue(4) on the full queue 1 2 3");
        });

        test("Q9", 1, "a failed enqueue() leaves the queue unchanged", () -> {
            CircularQueue q = new CircularQueue(3);
            q.enqueue(1);
            q.enqueue(2);
            q.enqueue(3);
            try {
                q.enqueue(4);
            } catch (RuntimeException e) {
                // expected; the exception type is checked in Q8
            }
            checkEquals(3, q.size(), "size() after the failed enqueue(4)");
            checkEquals(1, q.dequeue(), "1st dequeue() after the failed enqueue(4)");
            checkEquals(2, q.dequeue(), "2nd dequeue() after the failed enqueue(4)");
            checkEquals(3, q.dequeue(), "3rd dequeue() after the failed enqueue(4)");
        });

        test("Q10", 1, "the constructor rejects capacity < 1 but accepts 1", () -> {
            checkThrows(IllegalArgumentException.class, () -> new CircularQueue(0), "new CircularQueue(0)");
            checkThrows(IllegalArgumentException.class, () -> new CircularQueue(-5), "new CircularQueue(-5)");
            new CircularQueue(1);   // the smallest legal capacity must not throw
        });

        test("Q11", 1, "random enqueues and dequeues match a reference queue", () -> {
            Random random = new Random(2026);
            for (int capacity : new int[] {2, 3, 5, 8}) {
                CircularQueue q = new CircularQueue(capacity);
                ArrayDeque<Integer> expected = new ArrayDeque<>();   // used as a queue
                for (int i = 1; i <= 5000; i++) {
                    boolean add = random.nextBoolean();
                    if (add && expected.size() < capacity) {
                        int x = random.nextInt(2001) - 1000;
                        q.enqueue(x);
                        expected.addLast(x);
                    } else if (!add && !expected.isEmpty()) {
                        checkEquals(expected.removeFirst(), q.dequeue(),
                                "dequeue() at operation " + i + " with capacity " + capacity);
                    }
                }
            }
        });

        endPart();
    }

    // ------------------------------------------------------------------
    // Part 3(a): StackApps.toBinary (5 marks)
    // ------------------------------------------------------------------

    private static void binaryTests() {
        startPart("Part 3(a): StackApps.toBinary");

        test("B1", 1, "toBinary(0) returns \"0\"", () -> {
            checkEquals("0", StackApps.toBinary(0), "toBinary(0)");
        });

        test("B2", 2, "toBinary of 1, 2, 5, 6, 13 and 255", () -> {
            int[] inputs = {1, 2, 5, 6, 13, 255};
            String[] answers = {"1", "10", "101", "110", "1101", "11111111"};
            for (int i = 0; i < inputs.length; i++) {
                checkEquals(answers[i], StackApps.toBinary(inputs[i]), "toBinary(" + inputs[i] + ")");
            }
        });

        test("B3", 1, "toBinary of 1 to 5000 and of large values", () -> {
            for (int n = 1; n <= 5000; n++) {
                checkEquals(Integer.toBinaryString(n), StackApps.toBinary(n), "toBinary(" + n + ")");
            }
            for (int n : new int[] {65536, 1000000, 123456789, Integer.MAX_VALUE}) {
                checkEquals(Integer.toBinaryString(n), StackApps.toBinary(n), "toBinary(" + n + ")");
            }
        });

        test("B4", 1, "toBinary of a negative number throws IllegalArgumentException", () -> {
            checkThrows(IllegalArgumentException.class, () -> StackApps.toBinary(-1), "toBinary(-1)");
            checkThrows(IllegalArgumentException.class, () -> StackApps.toBinary(-100), "toBinary(-100)");
        });

        endPart();
    }

    // ------------------------------------------------------------------
    // Part 3(b): StackApps.reverse (5 marks)
    // ------------------------------------------------------------------

    private static void reverseTests() {
        startPart("Part 3(b): StackApps.reverse");

        test("R1", 2, "reverse turns 1 2 3 4 into 4 3 2 1", () -> {
            CircularQueue q = queueOf(6, 1, 2, 3, 4);
            StackApps.reverse(q);
            checkContents(q, new int[] {4, 3, 2, 1}, "after reversing 1 2 3 4");
        });

        test("R2", 1, "reverse leaves an empty or one-element queue unchanged", () -> {
            CircularQueue empty = new CircularQueue(3);
            StackApps.reverse(empty);
            checkTrue(empty.isEmpty(), "an empty queue should still be empty after reverse");
            CircularQueue one = queueOf(3, 42);
            StackApps.reverse(one);
            checkContents(one, new int[] {42}, "after reversing the one-element queue 42");
        });

        test("R3", 1, "reverse works on a full queue that wraps around the array", () -> {
            CircularQueue q = queueOf(5, 1, 2, 3, 4, 5);
            q.dequeue();
            q.dequeue();
            q.dequeue();
            q.enqueue(6);
            q.enqueue(7);
            q.enqueue(8);   // full: 4 5 6 7 8, with 6 7 8 wrapped into indices 0-2
            StackApps.reverse(q);
            checkContents(q, new int[] {8, 7, 6, 5, 4}, "after reversing the wrapped, full queue 4 5 6 7 8");
        });

        test("R4", 1, "reverse with negatives and duplicates; twice restores the order", () -> {
            CircularQueue q = queueOf(8, 5, -3, 5, 0, 12, -3);
            StackApps.reverse(q);
            checkContents(q, new int[] {-3, 12, 0, 5, -3, 5}, "after reversing 5 -3 5 0 12 -3 once");
            StackApps.reverse(q);
            checkContents(q, new int[] {5, -3, 5, 0, 12, -3}, "after reversing it a second time");
        });

        endPart();
    }

    /** Returns a new queue with the given capacity, holding the values front to back. */
    private static CircularQueue queueOf(int capacity, int... values) {
        CircularQueue q = new CircularQueue(capacity);
        for (int v : values) {
            q.enqueue(v);
        }
        return q;
    }

    /** Checks that q holds exactly the expected values, front to back. Leaves q unchanged. */
    private static void checkContents(CircularQueue q, int[] expected, String when) {
        checkEquals(expected.length, q.size(), "size() " + when);
        for (int i = 0; i < expected.length; i++) {
            int x = q.dequeue();
            checkEquals(expected[i], x, "element " + (i + 1) + " from the front " + when);
            q.enqueue(x);   // rotate it to the back, so q ends up unchanged
        }
    }

    // ------------------------------------------------------------------
    // Test runner and checks
    // ------------------------------------------------------------------

    /** Runs this program again in a JVM with a 256 MB heap, then exits with its exit code. */
    private static void rerunWithSmallHeap() throws InterruptedException {
        String java = Paths.get(System.getProperty("java.home"), "bin", "java").toString();
        String classPath = System.getProperty("java.class.path");
        try {
            Process child = new ProcessBuilder(java, "-Xmx256m", "-cp", classPath, "MarkerTests", "small-heap")
                    .inheritIO()
                    .start();
            System.exit(child.waitFor());
        } catch (IOException e) {
            System.out.println("(Could not start a second JVM; running in this one. If a test times out,"
                    + " re-run with: java -Xmx256m MarkerTests)");
        }
    }

    /** The body of a test. It fails by throwing an exception. */
    private interface Body {
        void run() throws Throwable;
    }

    /** Thrown by the check methods when a check fails. */
    private static class CheckFailed extends RuntimeException {
        private static final long serialVersionUID = 1L;

        CheckFailed(String message) {
            super(message);
        }
    }

    private static void startPart(String title) {
        System.out.println();
        System.out.println(title);
        partScore = 0;
        partMax = 0;
    }

    private static void endPart() {
        System.out.println("  Subtotal: " + partScore + " / " + partMax);
    }

    /** Runs one test and prints the result. */
    private static void test(String id, int marks, String description, Body body) {
        String problem = runWithTimeLimit(body);
        int earned = (problem == null) ? marks : 0;
        partScore += earned;
        partMax += marks;
        totalScore += earned;
        totalMax += marks;
        System.out.printf("  %-4s %s %d/%d  %s%n", id, problem == null ? "PASS" : "FAIL", earned, marks, description);
        if (problem != null) {
            System.out.println("       -> " + problem);
        }
    }

    private static final StackTraceElement[] NO_TRACE = new StackTraceElement[0];

    /**
     * Runs a test body in its own thread, with a time limit.
     * Returns null if the test passed, or a description of the problem.
     */
    private static String runWithTimeLimit(Body body) {
        final Throwable[] failure = new Throwable[1];
        Thread runner = new Thread(() -> {
            try {
                body.run();
            } catch (Throwable e) {
                failure[0] = e;
            }
        });
        runner.setDaemon(true);   // a test stuck in an infinite loop must not keep the program alive
        runner.start();
        joinQuietly(runner, TIME_LIMIT_MS);

        if (runner.isAlive()) {
            // Note where the test is stuck. Then give a loop that keeps allocating time to run
            // out of memory and stop, so that it cannot slow down or crash the next test.
            // Nothing else is allocated before that, because the heap may be almost full.
            StackTraceElement[] stuckAt;
            try {
                stuckAt = runner.getStackTrace();
            } catch (OutOfMemoryError e) {
                stuckAt = NO_TRACE;
            }
            joinQuietly(runner, GRACE_MS);
            return "TIMEOUT: still running after " + TIME_LIMIT_MS / 1000 + " seconds"
                    + whereInStudentCode(stuckAt) + " (infinite loop?)";
        }
        if (failure[0] == null) {
            return null;
        }
        if (failure[0] instanceof CheckFailed) {
            return failure[0].getMessage();
        }
        return "unexpected " + describe(failure[0]);
    }

    private static void joinQuietly(Thread thread, long millis) {
        try {
            thread.join(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Describes an exception and the line of student code it came from. */
    private static String describe(Throwable e) {
        String text = e.getClass().getSimpleName();
        if (e.getMessage() != null) {
            text += " (" + e.getMessage() + ")";
        }
        text += whereInStudentCode(e.getStackTrace());
        if (e instanceof OutOfMemoryError) {
            text += " - probably a loop that never ends";
        } else if (e instanceof StackOverflowError) {
            text += " - probably recursion that never ends";
        }
        return text;
    }

    /** Returns " in A.m, line 12, called from B.n, line 34" for the first two frames of student code. */
    private static String whereInStudentCode(StackTraceElement[] trace) {
        StringBuilder where = new StringBuilder();
        int shown = 0;
        for (StackTraceElement frame : trace) {
            String name = frame.getClassName();
            boolean studentCode = name.equals("LinkedStack") || name.equals("CircularQueue")
                    || name.equals("StackApps");
            if (studentCode && shown < 2) {
                where.append(shown == 0 ? " in " : ", called from ")
                     .append(name).append('.').append(frame.getMethodName())
                     .append(", line ").append(frame.getLineNumber());
                shown++;
            }
        }
        return where.toString();
    }

    private static void checkEquals(int expected, int actual, String what) {
        if (expected != actual) {
            throw new CheckFailed(what + ": expected " + expected + " but got " + actual);
        }
    }

    private static void checkEquals(String expected, String actual, String what) {
        if (!expected.equals(actual)) {
            String got = (actual == null) ? "null" : "\"" + actual + "\"";
            throw new CheckFailed(what + ": expected \"" + expected + "\" but got " + got);
        }
    }

    private static void checkTrue(boolean condition, String what) {
        if (!condition) {
            throw new CheckFailed(what);
        }
    }

    private static void checkThrows(Class<? extends Throwable> type, Body code, String what) {
        try {
            code.run();
        } catch (Throwable e) {
            if (type.isInstance(e)) {
                return;
            }
            throw new CheckFailed(what + ": expected " + type.getSimpleName() + " but got " + describe(e));
        }
        throw new CheckFailed(what + ": expected " + type.getSimpleName() + " but nothing was thrown");
    }

    // ------------------------------------------------------------------
    // Rule checks: warnings only, for the marker to confirm by reading the code
    // ------------------------------------------------------------------

    private static final Pattern JAVA_UTIL = Pattern.compile("java\\.util\\.(?!NoSuchElementException\\b)[\\w*]");
    private static final Pattern LOOP = Pattern.compile("\\b(for|while)\\s*\\(");
    private static final Pattern LIBRARY_BINARY = Pattern.compile(
            "toBinaryString|toUnsignedString|String\\.format|toString\\s*\\([^)]*,\\s*2\\s*\\)");
    private static final Pattern NEW_STACK = Pattern.compile("new\\s+LinkedStack\\s*\\(");

    private static void ruleChecks() {
        System.out.println();
        System.out.println("Rule checks (warnings only: confirm each one by reading the code)");
        int warnings = 0;
        for (String file : new String[] {"LinkedStack.java", "CircularQueue.java", "StackApps.java"}) {
            String[] lines;
            try {
                lines = new String(Files.readAllBytes(Paths.get(file)), StandardCharsets.UTF_8).split("\n");
            } catch (IOException e) {
                System.out.println("  could not read " + file);
                warnings++;
                continue;
            }
            boolean isPart3 = file.equals("StackApps.java");
            int stacksCreated = 0;
            for (int i = 0; i < lines.length; i++) {
                String trimmed = lines[i].trim();
                if (trimmed.startsWith("//") || trimmed.startsWith("*") || trimmed.startsWith("/*")) {
                    continue;   // a comment line
                }
                String code = trimmed.replaceAll("//.*", "");   // drop an end-of-line comment
                String warning = null;
                if (JAVA_UTIL.matcher(code).find()) {
                    warning = "java.util is not allowed (Rule 2)";
                } else if (!isPart3 && LOOP.matcher(code).find()) {
                    warning = "loop in Part 1 or 2 (Rule 3: every operation must be O(1)); see M1/M2";
                } else if (isPart3 && LIBRARY_BINARY.matcher(code).find()) {
                    warning = "library conversion (toBinary earns 0 if it relies on this)";
                } else if (code.contains("System.out") || code.contains("System.err")) {
                    warning = "printing (leftover debugging?); see M3";
                }
                if (warning != null) {
                    warnings++;
                    System.out.println("  " + file + ", line " + (i + 1) + ": " + warning);
                    System.out.println("      " + trimmed);
                }
                Matcher m = NEW_STACK.matcher(code);
                while (m.find()) {
                    stacksCreated++;
                }
            }
            if (isPart3 && stacksCreated < 2) {
                warnings++;
                System.out.println("  StackApps.java creates " + stacksCreated + " LinkedStack(s): check that"
                        + " toBinary and reverse both use one (Part 3 rule)");
            }
        }
        if (warnings == 0) {
            System.out.println("  none");
        }
    }
}
