/*
 * Lab4Grader: the autograder for CMPT 225 Lab 4 (stacks and queues),
 * https://github.com/sfucmpt225/lab4
 *
 * 14 marks, one per method, as in the README's rubric:
 *     Part 1  LinkedStack     push, pop, peek, isEmpty, size                                 5
 *     Part 2  CircularQueue   constructor, enqueue, dequeue, peek, isEmpty, isFull, size     7
 *     Part 3  StackApps       toBinary, reverse                                              2
 * A method earns its mark only if it passes ALL of its checks (see defineChecks below) and
 * breaks none of the lab rules. Nothing is marked by hand.
 *
 * Needs a JDK, version 17 or newer (21 or newer is best, since the lab uses Java 21).
 *
 *     javac Lab4Grader.java
 *     java Lab4Grader submissions.zip          the zip Canvas gives you ("Download Submissions")
 *     java Lab4Grader submissions/             a folder of student zips (or of unzipped student folders)
 *     java Lab4Grader smithjohn_..._lab4.zip   one submission: prints its report
 *     java Lab4Grader path/to/lab4             one unzipped project folder: prints its report
 *
 * Folder mode writes grading-results/grades.csv (one row per student, one column per method)
 * and grading-results/feedback/ (one report per student, ready to send). The notes column flags
 * what may deserve a look: code that does not compile, a missing file, a rule that cost a mark,
 * an infinite loop or System.exit(), and fields not used the way the README describes.
 *
 * What the grader does on its own:
 *   - It finds the source files anywhere in a submission (nested folders, a zip inside the zip,
 *     loose .java files uploaded to Canvas, with or without a package line) and compiles them
 *     itself; class files in target/ are ignored. Only Node, LinkedStack, CircularQueue and
 *     StackApps are compiled (plus any extra class they need), so a broken SampleTests.java costs
 *     nothing. A missing file is replaced by the starter version, whose methods score 0.
 *   - A submission that does not compile scores 0. Its report lists the compiler's errors.
 *   - The checks run in a separate JVM. Whatever the student's code throws (StackOverflowError
 *     and OutOfMemoryError included) is caught: that check fails, the report says what was thrown
 *     and on which line, and grading carries on. An infinite loop (TIME_LIMIT_MS) or a call to
 *     System.exit() fails only the check it happened in; a new JVM carries on with the rest.
 *   - Each method is tested on its own, so a bug in one method only costs that method's mark:
 *       Parts 1 and 2: a check first sets the object up through the given fields (top and size;
 *       data, front and count) and calls only the method being tested. If that fails, the same
 *       check is repeated using public methods only, so a student who stored things a little
 *       differently from the README is not penalized (the notes flag it).
 *       Part 3: StackApps is run with the grader's own LinkedStack and CircularQueue first, then
 *       with the student's.
 *   - The lab rules are checked in the source code. If ENFORCE_RULES is true, a method that breaks
 *     one scores 0 (helper methods it calls count as part of it):
 *       Rule 2: anything from java.util except NoSuchElementException;
 *       Rule 3: a loop, recursion or array copying in a Part 1 or Part 2 method (the constructor
 *               may loop, see RULE_3_COVERS_CONSTRUCTOR);
 *       Rule 4: a Part 3 method that never uses a LinkedStack;
 *       Part 3: toBinary calling Integer.toBinaryString, Integer.toString(n, 2), String.format (except
 *               in an exception's message) and the like; reverse using an array, a queue or Nodes
 *               as extra storage.
 *     When a method fails its checks anyway, the report still lists the rules it breaks.
 *   - Changing a method's name or parameters fails its checks. Changing only its return type
 *     (int to Integer, say) is accepted, with a note.
 *   - Anything the student's code prints is hidden.
 *
 * Keep this file from students: it contains a working LinkedStack and CircularQueue.
 * Student code runs with your permissions; run the grader in a VM or container if that worries you.
 */

import com.sun.source.tree.BlockTree;
import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.DoWhileLoopTree;
import com.sun.source.tree.EnhancedForLoopTree;
import com.sun.source.tree.ExpressionTree;
import com.sun.source.tree.ForLoopTree;
import com.sun.source.tree.IdentifierTree;
import com.sun.source.tree.MemberReferenceTree;
import com.sun.source.tree.MemberSelectTree;
import com.sun.source.tree.MethodInvocationTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.NewArrayTree;
import com.sun.source.tree.NewClassTree;
import com.sun.source.tree.ThrowTree;
import com.sun.source.tree.Tree;
import com.sun.source.tree.VariableTree;
import com.sun.source.tree.WhileLoopTree;
import com.sun.source.util.JavacTask;
import com.sun.source.util.TreePath;
import com.sun.source.util.TreePathScanner;
import com.sun.source.util.Trees;

import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.PackageElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.Types;
import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.StandardLocation;
import javax.tools.ToolProvider;
import java.io.BufferedWriter;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.CodeSource;
import java.security.SecureRandom;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.Enumeration;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;

public class Lab4Grader {

    // ======================================================================
    //  Settings
    // ======================================================================

    /** If true, a method that breaks a lab rule scores 0. If false, rule breaks are only reported. */
    static final boolean ENFORCE_RULES = true;

    /** If true, Rule 3 (no loops) also applies to the CircularQueue constructor. */
    static final boolean RULE_3_COVERS_CONSTRUCTOR = false;

    /** Each attempt at a check must finish within this many milliseconds. */
    static final long TIME_LIMIT_MS = 2000;

    /** Folder mode writes its results here, relative to the folder the grader is run from. */
    static final Path RESULTS_DIR = Paths.get("grading-results");

    // ======================================================================
    //  The rubric: one mark per method
    // ======================================================================

    static final int LS_PUSH = 0, LS_POP = 1, LS_PEEK = 2, LS_IS_EMPTY = 3, LS_SIZE = 4,
            CQ_NEW = 5, CQ_ENQUEUE = 6, CQ_DEQUEUE = 7, CQ_PEEK = 8, CQ_IS_EMPTY = 9, CQ_IS_FULL = 10, CQ_SIZE = 11,
            SA_TO_BINARY = 12, SA_REVERSE = 13;

    static final Graded[] GRADED = {
        new Graded(1, "LinkedStack", "public void push(int x)"),
        new Graded(1, "LinkedStack", "public int pop()"),
        new Graded(1, "LinkedStack", "public int peek()"),
        new Graded(1, "LinkedStack", "public boolean isEmpty()"),
        new Graded(1, "LinkedStack", "public int size()"),
        new Graded(2, "CircularQueue", "public CircularQueue(int capacity)"),
        new Graded(2, "CircularQueue", "public void enqueue(int x)"),
        new Graded(2, "CircularQueue", "public int dequeue()"),
        new Graded(2, "CircularQueue", "public int peek()"),
        new Graded(2, "CircularQueue", "public boolean isEmpty()"),
        new Graded(2, "CircularQueue", "public boolean isFull()"),
        new Graded(2, "CircularQueue", "public int size()"),
        new Graded(3, "StackApps", "public static String toBinary(int n)"),
        new Graded(3, "StackApps", "public static void reverse(CircularQueue q)"),
    };

    static final String[] PART_TITLES = {"", "Part 1: LinkedStack", "Part 2: CircularQueue", "Part 3: StackApps"};

    /** The lab rules a method can break. */
    enum Rule {
        NO_JAVA_UTIL("Rule 2 (nothing from java.util except NoSuchElementException)"),
        CONSTANT_TIME("Rule 3 (O(1): no loops, never shift elements)"),
        USES_STACK("Rule 4 (Part 3 must use a LinkedStack)"),
        NO_CONVERSION("Part 3 (a) (no Integer.toBinaryString, Integer.toString(n, 2) or String.format)"),
        ONLY_STACK_STORAGE("Part 3 (b) (a LinkedStack is the only extra storage)");

        final String title;

        Rule(String title) {
            this.title = title;
        }
    }

    static List<Rule> rulesFor(int g) {
        List<Rule> rules = new ArrayList<>(List.of(Rule.NO_JAVA_UTIL));
        if (GRADED[g].part < 3 && (g != CQ_NEW || RULE_3_COVERS_CONSTRUCTOR)) rules.add(Rule.CONSTANT_TIME);
        if (g == SA_TO_BINARY) rules.addAll(List.of(Rule.USES_STACK, Rule.NO_CONVERSION));
        if (g == SA_REVERSE) rules.addAll(List.of(Rule.USES_STACK, Rule.ONLY_STACK_STORAGE));
        return rules;
    }

    // ======================================================================
    //  The checks. A method's mark needs every one of its checks to pass.
    //  Stacks are written top first; queues front first, with the capacity of
    //  the array and the index of the front element. The right answer for each
    //  call is worked out by a model of a correct stack or queue.
    // ======================================================================

    static final List<Check> CHECKS = defineChecks();

    static List<Check> defineChecks() {
        List<Check> c = new ArrayList<>();

        // ---- Part 1: LinkedStack ----
        stackCheck(c, LS_PUSH, "push onto an empty stack", stack(), push(7));
        stackCheck(c, LS_PUSH, "push onto a stack of two", stack(20, 10), push(30));
        stackCheck(c, LS_PUSH, "push 0, a negative number, Integer.MAX_VALUE and Integer.MIN_VALUE",
                stack(), push(0), push(-5), push(Integer.MAX_VALUE), push(Integer.MIN_VALUE));
        stackCheck(c, LS_PUSH, "push 10,000 values", stack(), pushes(1, 10_000));

        stackCheck(c, LS_POP, "pop() returns the top value and removes it", stack(30, 20, 10), pop());
        stackCheck(c, LS_POP, "pop() the only value", stack(7), pop());
        stackCheck(c, LS_POP, "pop() on an empty stack throws NoSuchElementException", stack(), pop());
        stackCheck(c, LS_POP, "pop() until the stack is empty, then once more",
                stack(), push(1), push(2), push(3), pop(), pop(), pop(), pop());

        stackCheck(c, LS_PEEK, "peek() returns the top value without removing it", stack(30, 20, 10), peek());
        stackCheck(c, LS_PEEK, "peek() twice, pop(), then peek() again", stack(8, 5), peek(), peek(), pop(), peek());
        stackCheck(c, LS_PEEK, "peek() on an empty stack throws NoSuchElementException", stack(), peek());
        stackCheck(c, LS_PEEK, "peek() on a stack that has just been emptied", stack(), push(4), pop(), peek());

        stackCheck(c, LS_IS_EMPTY, "a new stack is empty", stack(), isEmpty());
        stackCheck(c, LS_IS_EMPTY, "a stack of one is not empty", stack(7), isEmpty());
        stackCheck(c, LS_IS_EMPTY, "a stack of three is not empty", stack(3, 2, 1), isEmpty());
        stackCheck(c, LS_IS_EMPTY, "a stack that has just been emptied is empty",
                stack(), push(1), push(2), pop(), pop(), isEmpty());

        stackCheck(c, LS_SIZE, "a new stack has size 0", stack(), size());
        stackCheck(c, LS_SIZE, "size() after 3 pushes and 1 pop", stack(), push(1), push(2), push(3), pop(), size());
        stackCheck(c, LS_SIZE, "size() of a stack of 1,000", stack(range(1000, 1)), size());
        stackCheck(c, LS_SIZE, "size() twice does not change the stack", stack(3, 2, 1), size(), size());

        // ---- Part 2: CircularQueue ----
        constructorCheck(c, 5);
        constructorCheck(c, 1);
        constructorThrows(c, 0);
        constructorThrows(c, -5);

        queueCheck(c, CQ_ENQUEUE, "enqueue into an empty queue", queue(5, 0), enqueue(7));
        queueCheck(c, CQ_ENQUEUE, "enqueue after the front has moved", queue(5, 2, 10, 20), enqueue(30));
        queueCheck(c, CQ_ENQUEUE, "enqueue wraps around the end of the array (the README's example)",
                queue(4, 3, 4), enqueue(5), enqueue(6));
        queueCheck(c, CQ_ENQUEUE, "enqueue into a full queue throws IllegalStateException and changes nothing",
                queue(3, 1, 1, 2, 3), enqueue(4));
        queueCheck(c, CQ_ENQUEUE, "fill a queue, empty it, then fill it again (capacity 3)", queue(3, 0),
                enqueue(1), enqueue(2), enqueue(3), enqueue(4), dequeue(), dequeue(), dequeue(),
                enqueue(5), enqueue(6), enqueue(7), enqueue(8));
        queueCheck(c, CQ_ENQUEUE, "a queue of capacity 1", queue(1, 0), enqueue(9), enqueue(10), dequeue(), enqueue(11));

        queueCheck(c, CQ_DEQUEUE, "dequeue returns the front value and removes it", queue(5, 0, 10, 20, 30), dequeue());
        queueCheck(c, CQ_DEQUEUE, "dequeue moves the front around the end of the array", queue(4, 3, 4, 5, 6), dequeue(), dequeue());
        queueCheck(c, CQ_DEQUEUE, "dequeue on an empty queue throws NoSuchElementException", queue(3, 1), dequeue());
        queueCheck(c, CQ_DEQUEUE, "dequeue until the queue is empty, then once more",
                queue(3, 2, 7, 8, 9), dequeue(), dequeue(), dequeue(), dequeue());
        queueCheck(c, CQ_DEQUEUE, "many enqueues and dequeues, wrapping around many times (capacity 3)", queue(3, 0), cycles(20));

        queueCheck(c, CQ_PEEK, "peek returns the front value without removing it", queue(5, 0, 5, 8), peek(), peek(), dequeue(), peek());
        queueCheck(c, CQ_PEEK, "peek after the front wraps around", queue(4, 3, 4, 5), peek(), dequeue(), peek());
        queueCheck(c, CQ_PEEK, "peek on an empty queue throws NoSuchElementException", queue(3, 0), peek());
        queueCheck(c, CQ_PEEK, "peek on a queue that has just been emptied", queue(2, 1, 1), dequeue(), peek());

        queueCheck(c, CQ_IS_EMPTY, "a new queue is empty", queue(3, 0), isEmpty());
        queueCheck(c, CQ_IS_EMPTY, "a queue holding two values is not empty", queue(3, 2, 1, 2), isEmpty());
        queueCheck(c, CQ_IS_EMPTY, "a full queue is not empty", queue(2, 1, 1, 2), isEmpty());
        queueCheck(c, CQ_IS_EMPTY, "a queue that has just been emptied is empty", queue(3, 2, 5), dequeue(), isEmpty());

        queueCheck(c, CQ_IS_FULL, "an empty queue is not full", queue(3, 0), isFull());
        queueCheck(c, CQ_IS_FULL, "a partly filled queue is not full", queue(3, 2, 1, 2), isFull());
        queueCheck(c, CQ_IS_FULL, "a full queue is full", queue(3, 0, 1, 2, 3), isFull());
        queueCheck(c, CQ_IS_FULL, "a full queue that wraps around the end of the array is full", queue(4, 2, 1, 2, 3, 4), isFull());
        queueCheck(c, CQ_IS_FULL, "a queue of capacity 1", queue(1, 0), isFull(), enqueue(9), isFull(), dequeue(), isFull());

        queueCheck(c, CQ_SIZE, "a new queue has size 0", queue(3, 0), size());
        queueCheck(c, CQ_SIZE, "size() as a queue fills up", queue(3, 0), size(), enqueue(1), size(), enqueue(2), enqueue(3), size());
        queueCheck(c, CQ_SIZE, "size() after the front wraps around, and it changes nothing",
                queue(4, 3, 4, 5, 6), size(), size(), dequeue(), size());

        // ---- Part 3: StackApps ----
        toBinaryCheck(c, "toBinary(0) returns \"0\"", 0);
        toBinaryCheck(c, "toBinary of 1, 2, 6 and 13", 1, 2, 6, 13);
        toBinaryCheck(c, "toBinary of 255, 1024 and Integer.MAX_VALUE", 255, 1024, Integer.MAX_VALUE);
        toBinaryCheck(c, "toBinary of -1, -4 and Integer.MIN_VALUE throws IllegalArgumentException", -1, -4, Integer.MIN_VALUE);

        reverseCheck(c, "reverse turns 1 2 3 4 into 4 3 2 1", queue(5, 0, 1, 2, 3, 4));
        reverseCheck(c, "reverse a full queue that wraps around the end of the array", queue(5, 3, 10, 20, 30, 40, 50));
        reverseCheck(c, "reverse an empty queue", queue(3, 1));
        reverseCheck(c, "reverse a queue holding one value", queue(1, 0, 42));
        reverseCheck(c, "reverse a queue of 1,000 values", queue(1000, 500, range(1, 1000)));

        return Collections.unmodifiableList(c);
    }

    // ---- building blocks for the checks ----

    static int[] stack(int... topFirst) {
        return topFirst;
    }

    static QueueStart queue(int capacity, int front, int... frontFirst) {
        return new QueueStart(capacity, front, frontFirst);
    }

    static int[] range(int from, int to) {
        int[] values = new int[Math.abs(to - from) + 1];
        for (int i = 0; i < values.length; i++) values[i] = from <= to ? from + i : from - i;
        return values;
    }

    static Op push(int x) { return new Op("push", x); }
    static Op pop() { return new Op("pop"); }
    static Op peek() { return new Op("peek"); }
    static Op isEmpty() { return new Op("isEmpty"); }
    static Op size() { return new Op("size"); }
    static Op enqueue(int x) { return new Op("enqueue", x); }
    static Op dequeue() { return new Op("dequeue"); }
    static Op isFull() { return new Op("isFull"); }

    static Op[] pushes(int from, int to) {
        Op[] ops = new Op[to - from + 1];
        for (int i = 0; i < ops.length; i++) ops[i] = push(from + i);
        return ops;
    }

    /** n times: enqueue two values, dequeue two values. */
    static Op[] cycles(int n) {
        List<Op> ops = new ArrayList<>();
        for (int i = 1; i <= n; i++) {
            ops.addAll(List.of(enqueue(2 * i - 1), enqueue(2 * i), dequeue(), dequeue()));
        }
        return ops.toArray(new Op[0]);
    }

    static void add(List<Check> list, int graded, String what, Mode[] modes, Body body) {
        list.add(new Check(list.size(), graded, what, modes, body));
    }

    static void stackCheck(List<Check> list, int graded, String what, int[] start, Op... ops) {
        String tested = GRADED[graded].name;
        Deque<Integer> model = new ArrayDeque<>();
        for (int v : start) model.addLast(v);
        validate(what, tested, ops, op -> stackStep(model, op));
        add(list, graded, what, new Mode[]{Mode.FIELDS, Mode.PUBLIC}, lab -> runStack(lab, tested, start, ops));
    }

    static void queueCheck(List<Check> list, int graded, String what, QueueStart start, Op... ops) {
        String tested = GRADED[graded].name;
        Deque<Integer> model = start.model();
        validate(what, tested, ops, op -> queueStep(model, start.capacity, op));
        add(list, graded, what, new Mode[]{Mode.FIELDS, Mode.PUBLIC}, lab -> runQueue(lab, tested, start, ops));
    }

    /** Guards against a badly written check: the method tested must be called, and set-up calls must not throw. */
    static void validate(String what, String tested, Op[] ops, java.util.function.Function<Op, Expect> model) {
        boolean calls = false;
        for (Op op : ops) {
            Expect e = model.apply(op);
            if (op.name.equals(tested)) calls = true;
            else if (e.exception != null) throw new IllegalStateException("Bad check \"" + what + "\": set-up call " + op.label() + " throws");
        }
        if (!calls) throw new IllegalStateException("Bad check \"" + what + "\": never calls " + tested);
    }

    static void constructorCheck(List<Check> list, int capacity) {
        String label = "new CircularQueue(" + capacity + ")";
        List<Op> workout = new ArrayList<>(List.of(isEmpty(), size(), isFull()));
        for (int i = 1; i <= capacity; i++) workout.add(enqueue(10 * i));
        workout.addAll(List.of(isFull(), size(), enqueue(-1)));
        for (int i = 1; i <= capacity; i++) workout.add(dequeue());
        workout.add(isEmpty());
        Op[] ops = workout.toArray(new Op[0]);
        add(list, CQ_NEW, label + " makes an empty queue of capacity " + capacity, new Mode[]{Mode.FIELDS, Mode.PUBLIC}, lab -> {
            if (lab.mode == Mode.FIELDS) {
                QueueUnderTest.construct(lab, capacity).checkNew(label);
            } else {
                runQueue(lab, "<init>", queue(capacity, 0), ops);   // every call goes to the student's code
            }
        });
    }

    static void constructorThrows(List<Check> list, int capacity) {
        String label = "new CircularQueue(" + capacity + ")";
        add(list, CQ_NEW, label + " throws IllegalArgumentException", new Mode[]{Mode.DIRECT}, lab -> {
            Outcome o = lab.construct(lab.cls("CircularQueue"), label, INT, capacity);
            new Story("").check(label, o, Expect.exception(IllegalArgumentException.class));
        });
    }

    static void toBinaryCheck(List<Check> list, String what, int... inputs) {
        add(list, SA_TO_BINARY, what, new Mode[]{Mode.GRADER_CLASSES, Mode.OWN_CLASSES}, lab -> {
            Class<?> apps = lab.cls("StackApps");
            Story story = new Story("");
            for (int n : inputs) {
                String label = "toBinary(" + n + ")";
                Expect e = n < 0 ? Expect.exception(IllegalArgumentException.class) : Expect.value(Integer.toBinaryString(n));
                story.check(label, lab.call(null, apps, "toBinary", INT, n), e);
            }
        });
    }

    static void reverseCheck(List<Check> list, String what, QueueStart start) {
        add(list, SA_REVERSE, what, new Mode[]{Mode.GRADER_CLASSES, Mode.OWN_CLASSES}, lab -> {
            Class<?> apps = lab.cls("StackApps");
            QueueUnderTest q = QueueUnderTest.fromPublicMethods(lab, start, null);
            Story story = new Story("q = " + showValues(start.values) + " (front first) in a CircularQueue of capacity " + start.capacity);
            story.check("reverse(q)", lab.call(null, apps, "reverse", new Class<?>[]{q.cls}, q.obj), Expect.nothing());
            story.step("reverse(q)");
            Deque<Integer> reversed = new ArrayDeque<>();
            for (int v : start.values) reversed.addFirst(v);
            q.checkByDequeuing(reversed, story, "q");
        });
    }

    // ---- the models: what a correct stack or queue does ----

    static Expect stackStep(Deque<Integer> model, Op op) {   // model: top first
        switch (op.name) {
            case "push":
                model.addFirst(op.arg);
                return Expect.nothing();
            case "pop":
                return model.isEmpty() ? Expect.exception(NoSuchElementException.class) : Expect.value(model.removeFirst());
            case "peek":
                return model.isEmpty() ? Expect.exception(NoSuchElementException.class) : Expect.value(model.peekFirst());
            case "isEmpty":
                return Expect.value(model.isEmpty());
            case "size":
                return Expect.value(model.size());
            default:
                throw new IllegalArgumentException(op.name);
        }
    }

    static Expect queueStep(Deque<Integer> model, int capacity, Op op) {   // model: front first
        switch (op.name) {
            case "enqueue":
                if (model.size() == capacity) return Expect.exception(IllegalStateException.class);
                model.addLast(op.arg);
                return Expect.nothing();
            case "dequeue":
                return model.isEmpty() ? Expect.exception(NoSuchElementException.class) : Expect.value(model.removeFirst());
            case "peek":
                return model.isEmpty() ? Expect.exception(NoSuchElementException.class) : Expect.value(model.peekFirst());
            case "isEmpty":
                return Expect.value(model.isEmpty());
            case "isFull":
                return Expect.value(model.size() == capacity);
            case "size":
                return Expect.value(model.size());
            default:
                throw new IllegalArgumentException(op.name);
        }
    }

    // ---- running a stack or queue check ----

    /**
     * FIELDS: the stack is set up through its fields; only calls to the method being tested go to
     * the student's code (the grader does the other calls itself, on the fields), and the fields
     * are checked after each such call. PUBLIC: every call goes to the student's code, and the
     * result is checked with size() and pop().
     */
    static void runStack(Lab lab, String tested, int[] start, Op[] ops) {
        boolean fields = lab.mode == Mode.FIELDS;
        StackUnderTest s = new StackUnderTest(lab);
        Deque<Integer> model = new ArrayDeque<>();
        for (int v : start) model.addLast(v);
        Story story;
        if (fields) {
            story = new Story(start.length == 0 ? "an empty stack" : "the stack " + showValues(start) + " (top first)");
            s.setFields(model);
        } else {
            story = new Story("new LinkedStack()");
            for (int i = start.length - 1; i >= 0; i--) s.publicCall(push(start[i]), Expect.nothing(), story);
        }
        for (int i = 0; i < ops.length; i++) {
            Op op = ops[i];
            Expect e = stackStep(model, op);
            if (fields && !op.name.equals(tested)) {
                s.simulate(op);
                story.step(op.label());
                continue;
            }
            s.publicCall(op, e, story);
            if (fields && (model.size() <= 64 || i == ops.length - 1)) s.checkFields(model, story);
        }
        if (fields) s.checkFields(model, story);
        else s.checkByPopping(model, story);
    }

    /** Like runStack, for a CircularQueue. */
    static void runQueue(Lab lab, String tested, QueueStart start, Op[] ops) {
        boolean fields = lab.mode == Mode.FIELDS;
        Story story;
        QueueUnderTest q;
        if (fields) {
            story = new Story((start.values.length == 0 ? "an empty queue" : "the queue " + showValues(start.values) + " (front first)")
                    + " in an array of capacity " + start.capacity + " with front = " + start.front);
            q = QueueUnderTest.fromFields(lab, start);
        } else {
            story = new Story("");
            q = QueueUnderTest.fromPublicMethods(lab, start, story);
        }
        Deque<Integer> model = start.model();
        for (int i = 0; i < ops.length; i++) {
            Op op = ops[i];
            Expect e = queueStep(model, start.capacity, op);
            if (fields && !op.name.equals(tested)) {
                q.simulate(op);
                story.step(op.label());
                continue;
            }
            q.publicCall(op, e, story);
            if (fields && (model.size() <= 64 || i == ops.length - 1)) q.checkFields(model, story);
        }
        if (fields) q.checkFields(model, story);
        else q.checkByDequeuing(model, story, null);
    }

    // ======================================================================
    //  Main
    // ======================================================================

    static Path runDir;              // temporary folder for this run
    static Path graderClasspath;     // where the test JVM finds this grader's classes
    static volatile Process currentTestJvm;
    static int submissionCounter = 0;

    public static void main(String[] args) throws Exception {
        if (args.length > 0 && args[0].equals(TEST_JVM_FLAG)) {
            testJvmMain(args);   // internal: this is the separate JVM that runs the checks
            return;
        }
        if (args.length != 1 || args[0].startsWith("-")) {
            printUsage();
            System.exit(args.length == 0 ? 0 : 1);
        }
        Path target = Paths.get(args[0]);
        if (!Files.exists(target)) {
            System.err.println("Not found: " + target);
            printUsage();
            System.exit(1);
        }
        if (ToolProvider.getSystemJavaCompiler() == null) {
            System.err.println("No Java compiler found. Run the grader with a JDK (version 17 or newer), not a JRE.");
            System.exit(1);
        }
        if (Runtime.version().feature() < 21) {
            System.err.println("Warning: this is Java " + Runtime.version().feature() + ", but the lab uses Java 21, so a submission"
                    + " that uses newer language features may fail to compile here. Use JDK 21 or newer if you can.");
        }
        runDir = Files.createTempDirectory("lab4-grader-");
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            Process p = currentTestJvm;
            if (p != null) p.destroyForcibly();
            deleteQuietly(runDir);
        }));
        try {
            graderClasspath = findGraderClasspath();
        } catch (Exception e) {
            System.err.println("Cannot start: " + e.getMessage());
            System.exit(1);
        }
        checkTestJvm();

        if (Files.isDirectory(target) && !isOneProject(target)) {
            gradeFolder(target);
        } else if (!Files.isDirectory(target) && isCanvasDownload(target)) {
            Path folder = Files.createDirectories(runDir.resolve("canvas-download"));
            unzipCanvasDownload(target, folder);
            gradeFolder(folder);
        } else {
            Result r = grade(List.of(target), stripExtension(target.getFileName().toString()));
            for (String line : report(r)) System.out.println(line);
        }
    }

    static void printUsage() {
        System.out.println("Usage:");
        System.out.println("  java Lab4Grader submissions.zip          grade the zip from Canvas (\"Download Submissions\")");
        System.out.println("  java Lab4Grader submissions/             grade a folder of student zips or unzipped student folders");
        System.out.println("  java Lab4Grader smithjohn_..._lab4.zip   grade one submission and print its report");
        System.out.println("  java Lab4Grader path/to/lab4             grade one unzipped project folder and print its report");
        System.out.println("Results of a folder go to " + RESULTS_DIR + File.separator + " (grades.csv and feedback" + File.separator + ").");
    }

    /** A folder holding one student's project (rather than a folder of submissions). */
    static boolean isOneProject(Path dir) throws IOException {
        try (Stream<Path> list = Files.list(dir)) {
            boolean project = false;
            for (Path p : list.collect(Collectors.toList())) {
                String name = p.getFileName().toString();
                String lower = name.toLowerCase(Locale.ROOT);
                if (lower.endsWith(".zip")) return false;
                if (name.equals("pom.xml") || (name.equals("src") && Files.isDirectory(p))) project = true;
                for (String cls : LAB_CLASSES) if (name.equalsIgnoreCase(cls + ".java")) project = true;
            }
            return project;
        }
    }

    /** A zip of student zips, which is what Canvas's "Download Submissions" gives. */
    static boolean isCanvasDownload(Path zip) {
        try (ZipFile zf = openZip(zip)) {
            int zips = 0;
            boolean canvasNames = false;
            for (Enumeration<? extends ZipEntry> en = zf.entries(); en.hasMoreElements(); ) {
                String name = en.nextElement().getName().replace('\\', '/');
                String lower = name.toLowerCase(Locale.ROOT);
                if (isJunkPath(name)) continue;
                if (lower.endsWith(".java")) return false;
                if (lower.endsWith(".zip")) {
                    zips++;
                    if (CANVAS_NAME.matcher(name.substring(name.lastIndexOf('/') + 1)).matches()) canvasNames = true;
                }
            }
            return zips >= 2 || canvasNames;
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    static void unzipCanvasDownload(Path zip, Path folder) throws IOException {
        try (ZipFile zf = openZip(zip)) {
            for (Enumeration<? extends ZipEntry> en = zf.entries(); en.hasMoreElements(); ) {
                ZipEntry e = en.nextElement();
                String name = e.getName().replace('\\', '/');
                if (e.isDirectory() || isJunkPath(name)) continue;
                Path out = folder.resolve(name).normalize();
                if (!out.startsWith(folder)) continue;   // a path that tries to leave the folder
                Files.createDirectories(out.getParent());
                try (InputStream in = zf.getInputStream(e)) {
                    Files.copy(in, out, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }

    // ======================================================================
    //  Folder mode
    // ======================================================================

    /** Canvas names each file lastfirst_[LATE_]userid_submissionid_originalname. */
    static final Pattern CANVAS_NAME = Pattern.compile("^([a-z0-9]+)_(late_)?(\\d+)_(\\d+)_(.+)$", Pattern.CASE_INSENSITIVE);

    static final class Submission {
        final String id;
        final List<Path> inputs = new ArrayList<>();
        String student = "", canvasId = "";
        boolean late;

        Submission(String id) {
            this.id = id;
        }
    }

    static void gradeFolder(Path folder) throws IOException {
        // Every file or folder in it is part of a submission. Canvas files are grouped by student,
        // so a student who uploaded loose .java files still counts once.
        Map<String, Submission> submissions = new TreeMap<>();
        Path results = RESULTS_DIR.toAbsolutePath().normalize();
        List<Path> entries;
        try (Stream<Path> list = Files.list(folder)) {
            entries = list.sorted().collect(Collectors.toList());
        }
        for (Path p : entries) {
            String name = p.getFileName().toString();
            if (isJunkName(name) || name.startsWith(".") || name.startsWith("Lab4Grader")
                    || p.toAbsolutePath().normalize().equals(results)) continue;
            Matcher m = CANVAS_NAME.matcher(name);
            String id = m.matches() ? m.group(1).toLowerCase(Locale.ROOT) + "_" + m.group(3) : stripExtension(name);
            Submission s = submissions.computeIfAbsent(id, Submission::new);
            s.inputs.add(p);
            if (m.matches()) {
                s.student = m.group(1).toLowerCase(Locale.ROOT);
                s.canvasId = m.group(3);
                s.late |= m.group(2) != null;
            }
        }
        if (submissions.isEmpty()) {
            System.out.println("No submissions found in " + folder);
            return;
        }

        Path feedbackDir = RESULTS_DIR.resolve("feedback");
        Files.createDirectories(feedbackDir);
        Path csvFile = RESULTS_DIR.resolve("grades.csv");
        System.out.println("Grading " + submissions.size() + " submission(s) ...");
        int sum = 0, count = 0, notCompiling = 0;
        try (BufferedWriter csv = Files.newBufferedWriter(csvFile, StandardCharsets.UTF_8)) {
            List<String> header = new ArrayList<>(List.of("submission", "student", "canvas_user_id", "late", "files"));
            for (Graded g : GRADED) header.add(g.column);
            header.addAll(List.of("part1", "part2", "part3", "total", "notes"));
            csv.write(String.join(",", header));
            csv.newLine();

            for (Submission s : submissions.values()) {
                count++;
                Result r = grade(s.inputs, s.id);
                sum += r.total();
                if (!r.compileErrors.isEmpty()) notCompiling++;
                Files.write(feedbackDir.resolve(safeFileName(s.id) + ".txt"), report(r), StandardCharsets.UTF_8);

                List<String> row = new ArrayList<>(List.of(s.id, s.student, s.canvasId, s.late ? "yes" : "",
                        s.inputs.stream().map(p -> p.getFileName().toString()).collect(Collectors.joining(" "))));
                for (int mark : r.marks) row.add(String.valueOf(mark));
                for (int part = 1; part <= 3; part++) row.add(String.valueOf(r.partTotal(part)));
                row.add(String.valueOf(r.total()));
                row.add(String.join("; ", r.csvNotes));
                csv.write(row.stream().map(Lab4Grader::csvField).collect(Collectors.joining(",")));
                csv.newLine();
                csv.flush();

                System.out.println(String.format("  [%d/%d] %-36s %2d / %d%s", count, submissions.size(), s.id, r.total(), GRADED.length,
                        r.csvNotes.isEmpty() ? "" : "   " + String.join("; ", r.csvNotes)));
            }
        }
        System.out.println();
        System.out.println(String.format(Locale.ROOT, "Done. Average: %.2f / %d over %d submission(s)%s.", (double) sum / count, GRADED.length,
                count, notCompiling == 0 ? "" : "; " + notCompiling + " did not compile"));
        System.out.println("Grades:   " + csvFile.toAbsolutePath());
        System.out.println("Feedback: " + feedbackDir.toAbsolutePath() + File.separator);
    }

    // ======================================================================
    //  Grading one submission
    // ======================================================================

    static final String[] LAB_CLASSES = {"Node", "LinkedStack", "CircularQueue", "StackApps"};
    static final Set<String> STUDENT_CLASSES = Set.of("LinkedStack", "CircularQueue", "StackApps");

    /** Grades one submission (one or more files or folders). Never throws: every problem ends up in the report. */
    static Result grade(List<Path> inputs, String id) {
        Result r = new Result(id);
        r.inputs = inputs.stream().map(p -> p.getFileName().toString()).collect(Collectors.joining(", "));
        Path work = null;
        try {
            work = Files.createDirectories(runDir.resolve("s" + (++submissionCounter)));
            Sources src = findSources(inputs, work.resolve("files"));
            r.reportNotes.addAll(src.notes);
            r.graded = src.describe();
            if (src.files.keySet().stream().noneMatch(STUDENT_CLASSES::contains)) {
                r.fatal = (src.problem != null ? src.problem + " " : "")
                        + "No LinkedStack.java, CircularQueue.java or StackApps.java was found, so every method scores 0.";
                r.csvNotes.add(src.problem != null ? src.problem : src.notes.isEmpty() ? "no source files found" : String.join(" ", src.notes));
                return r;
            }
            for (String cls : LAB_CLASSES) {
                if (src.files.containsKey(cls)) continue;
                if (cls.equals("Node")) {
                    r.reportNotes.add("Node.java was not found, so the given one was used.");
                } else {
                    r.reportNotes.add(cls + ".java was not found, so the starter version was used (its methods score 0).");
                    r.csvNotes.add("no " + cls + ".java");
                }
            }
            Path classDir = Files.createDirectories(work.resolve("classes"));
            Compiled c = compile(src, classDir);
            if (!c.ok) {
                r.compileErrors.addAll(c.errors);
                r.csvNotes.add("does not compile");
                return r;
            }
            if (c.extrasUsed) {
                r.reportNotes.add("Compiled together with " + src.extras.stream().map(p -> p.getFileName().toString())
                        .collect(Collectors.joining(", ")) + ", which the lab files need.");
            }
            r.ruleBreaks = ruleBreaks(c.facts);
            RunResult run = runChecks(work, classDir, graderClasses(c), c.classNames);
            r.fill(run);
        } catch (Throwable e) {
            r.fatal = "The grader could not finish this submission (" + oneLine(String.valueOf(e)) + "), so it scores 0 here."
                    + " Please grade it by hand.";
            r.csvNotes.add("GRADER ERROR, grade by hand: " + oneLine(String.valueOf(e)));
            Arrays.fill(r.marks, 0);
        } finally {
            deleteQuietly(work);
        }
        return r;
    }

    // ======================================================================
    //  Finding the source files in a submission
    // ======================================================================

    static final Set<String> SKIPPED_FOLDERS = Set.of("__macosx", "target", "build", "out", "bin", "nbproject",
            "node_modules", ".git", ".idea", ".vscode", ".settings");

    static final class Sources {
        final Map<String, Path> files = new LinkedHashMap<>();   // lab class name -> its file
        final Map<Path, String> shown = new HashMap<>();          // file -> its path as shown in reports
        final List<Path> extras = new ArrayList<>();              // other .java files next to the lab files
        final List<String> notes = new ArrayList<>();
        String folder;                                            // where the lab files are, as shown
        String problem;                                           // why nothing could be read

        String describe() {
            if (files.isEmpty()) return null;
            String names = files.keySet().stream().map(n -> n + ".java").collect(Collectors.joining(", "));
            return folder == null || folder.isEmpty() ? names : folder + "/ (" + names + ")";
        }
    }

    static Sources findSources(List<Path> inputs, Path work) throws IOException {
        Sources s = new Sources();
        List<Path> javaFiles = new ArrayList<>();
        int n = 0;
        for (Path input : inputs) {
            String name = input.getFileName().toString();
            String lower = name.toLowerCase(Locale.ROOT);
            if (Files.isDirectory(input)) {
                collectJavaFiles(input, input, inputs.size() == 1 ? "" : name + "/", javaFiles, s.shown);
            } else if (lower.endsWith(".zip")) {
                Path dest = work.resolve("zip" + (n++));
                try {
                    unzipSources(input, dest, "", s.shown, 0, new long[2]);
                } catch (IOException | RuntimeException e) {
                    s.problem = "Could not unzip " + name + " (" + oneLine(String.valueOf(e.getMessage())) + ").";
                    continue;
                }
                collectJavaFiles(dest, dest, null, javaFiles, s.shown);
            } else if (lower.endsWith(".java")) {
                Path dest = Files.createDirectories(work.resolve("loose"));
                Matcher m = CANVAS_NAME.matcher(name);
                String original = m.matches() ? m.group(5) : name;
                Path out = dest.resolve(original);
                for (int k = 2; Files.exists(out); k++) out = dest.resolve(k + "_" + original);
                Files.copy(input, out);
                s.shown.put(out, name);
                javaFiles.add(out);
            } else {
                s.notes.add("Ignored " + name + ": only .zip and .java files can be graded.");
            }
        }

        // Which files hold which lab class? Usually the file name says; otherwise the class it declares
        // (a renamed file, or a Canvas name such as smithjohn_123_456_LinkedStack-1.java).
        Map<String, List<Path>> candidates = new LinkedHashMap<>();
        for (Path f : javaFiles) {
            String cls = labClassOf(f);
            if (cls != null) candidates.computeIfAbsent(cls, k -> new ArrayList<>()).add(f);
        }
        if (candidates.isEmpty()) return s;

        // The folder holding most of the lab files is the student's source folder.
        Path best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (List<Path> list : candidates.values()) {
            for (Path f : list) {
                Path dir = f.getParent();
                double score = 0;
                for (String cls : STUDENT_CLASSES) if (hasFileIn(candidates.get(cls), dir)) score += 100;
                if (hasFileIn(candidates.get("Node"), dir)) score += 10;
                String shown = shownPath(s, dir);
                if (shown.contains("src/main/java")) score += 5;
                if (shown.toLowerCase(Locale.ROOT).contains("lab4")) score += 1;
                score -= dir.getNameCount() * 0.01;
                if (score > bestScore) {
                    bestScore = score;
                    best = dir;
                }
            }
        }
        s.folder = shownPath(s, best);

        for (String cls : LAB_CLASSES) {
            List<Path> list = candidates.get(cls);
            if (list == null) continue;
            final Path base = best;
            Path chosen = list.stream().max(Comparator
                    .comparing((Path f) -> f.getParent().equals(base))
                    .thenComparing(f -> commonPrefix(f.getParent(), base))
                    .thenComparing(f -> f.getFileName().toString().equals(cls + ".java"))
                    .thenComparing(Lab4Grader::lastModified)).get();
            s.files.put(cls, chosen);
            if (!chosen.getParent().equals(best)) s.notes.add(cls + ".java was taken from " + s.shown.get(chosen) + ".");
            List<String> others = list.stream().filter(f -> f != chosen).map(s.shown::get).collect(Collectors.toList());
            if (!others.isEmpty()) {
                s.notes.add("Found more than one " + cls + ".java; graded " + s.shown.get(chosen) + " and ignored "
                        + shorten(String.join(", ", others), 300) + ".");
            }
        }
        Set<Path> chosenFiles = new HashSet<>(s.files.values());
        for (Path f : javaFiles) {
            String fileName = f.getFileName().toString();
            if (f.getParent().equals(best) && !chosenFiles.contains(f) && labClassOf(f) == null
                    && !fileName.equalsIgnoreCase("SampleTests.java")) {
                s.extras.add(f);
            }
        }
        return s;
    }

    static boolean hasFileIn(List<Path> files, Path dir) {
        return files != null && files.stream().anyMatch(f -> f.getParent().equals(dir));
    }

    static String shownPath(Sources s, Path dir) {
        for (Map.Entry<Path, String> e : s.shown.entrySet()) {
            if (e.getKey().getParent().equals(dir)) {
                String shown = e.getValue();
                int slash = shown.lastIndexOf('/');
                return slash < 0 ? "" : shown.substring(0, slash);
            }
        }
        return "";
    }

    static int commonPrefix(Path a, Path b) {
        int n = 0;
        while (n < a.getNameCount() && n < b.getNameCount() && a.getName(n).equals(b.getName(n))) n++;
        return n;
    }

    static long lastModified(Path p) {
        try {
            return Files.getLastModifiedTime(p).toMillis();
        } catch (IOException e) {
            return 0;
        }
    }

    static final Pattern DECLARES_LAB_CLASS = Pattern.compile("\\b(?:class|interface|enum|record)\\s+(Node|LinkedStack|CircularQueue|StackApps)\\b");

    /** The lab class a .java file holds, or null. */
    static String labClassOf(Path f) {
        String base = stripExtension(f.getFileName().toString());
        if (base.equalsIgnoreCase("SampleTests")) return null;
        for (String cls : LAB_CLASSES) if (base.equalsIgnoreCase(cls)) return cls;
        try {
            Matcher m = DECLARES_LAB_CLASS.matcher(stripComments(readSource(f)));
            return m.find() ? m.group(1) : null;
        } catch (IOException e) {
            return null;
        }
    }

    static void collectJavaFiles(Path root, Path relativeTo, String shownPrefix, List<Path> out, Map<Path, String> shown) throws IOException {
        Files.walkFileTree(root, new java.nio.file.SimpleFileVisitor<Path>() {
            @Override
            public java.nio.file.FileVisitResult preVisitDirectory(Path dir, java.nio.file.attribute.BasicFileAttributes attrs) {
                if (!dir.equals(root) && SKIPPED_FOLDERS.contains(dir.getFileName().toString().toLowerCase(Locale.ROOT))) {
                    return java.nio.file.FileVisitResult.SKIP_SUBTREE;
                }
                return java.nio.file.FileVisitResult.CONTINUE;
            }

            @Override
            public java.nio.file.FileVisitResult visitFile(Path file, java.nio.file.attribute.BasicFileAttributes attrs) {
                String name = file.getFileName().toString();
                if (name.toLowerCase(Locale.ROOT).endsWith(".java") && !isJunkName(name) && attrs.size() < 2_000_000) {
                    out.add(file);
                    if (shownPrefix != null) shown.put(file, shownPrefix + slashes(relativeTo.relativize(file)));
                }
                return java.nio.file.FileVisitResult.CONTINUE;
            }

            @Override
            public java.nio.file.FileVisitResult visitFileFailed(Path file, IOException e) {
                return java.nio.file.FileVisitResult.CONTINUE;
            }
        });
    }

    /** Unzips the .java files (and the .java files of a zip inside the zip). budget = {files, bytes} so far. */
    static void unzipSources(Path zip, Path dest, String shownPrefix, Map<Path, String> shown, int depth, long[] budget) throws IOException {
        Files.createDirectories(dest);
        try (ZipFile zf = openZip(zip)) {
            for (Enumeration<? extends ZipEntry> en = zf.entries(); en.hasMoreElements(); ) {
                ZipEntry e = en.nextElement();
                String name = e.getName().replace('\\', '/');
                if (e.isDirectory() || isJunkPath(name)) continue;
                String lower = name.toLowerCase(Locale.ROOT);
                boolean java = lower.endsWith(".java");
                boolean innerZip = lower.endsWith(".zip") && depth == 0;
                if (!java && !innerZip) continue;
                long limit = java ? 2_000_000 : 100_000_000;
                if (e.getSize() > limit) continue;
                Path out = dest.resolve(name).normalize();
                if (!out.startsWith(dest)) continue;   // a path that tries to leave the folder
                if (++budget[0] > 20_000) throw new IOException("too many files");
                Files.createDirectories(out.getParent());
                try (InputStream in = zf.getInputStream(e); OutputStream os = Files.newOutputStream(out)) {
                    byte[] buffer = new byte[65536];
                    long written = 0;
                    for (int k; (k = in.read(buffer)) > 0; ) {
                        written += k;
                        budget[1] += k;
                        if (written > limit || budget[1] > 300_000_000) throw new IOException("the zip is too large");
                        os.write(buffer, 0, k);
                    }
                }
                if (e.getLastModifiedTime() != null) Files.setLastModifiedTime(out, e.getLastModifiedTime());
                if (java) {
                    shown.put(out, shownPrefix + name);
                } else {
                    unzipSources(out, dest.resolve(name + ".unzipped"), shownPrefix + name + "!/", shown, depth + 1, budget);
                }
            }
        }
    }

    /** Opens a zip whose file names may not be in UTF-8 (as some Windows tools write them). */
    static ZipFile openZip(Path p) throws IOException {
        try {
            ZipFile zf = new ZipFile(p.toFile(), StandardCharsets.UTF_8);
            try {
                for (Enumeration<? extends ZipEntry> en = zf.entries(); en.hasMoreElements(); ) en.nextElement().getName();
                return zf;
            } catch (IllegalArgumentException e) {
                zf.close();
            }
        } catch (ZipException e) {
            String message = String.valueOf(e.getMessage()).toLowerCase(Locale.ROOT);
            if (!message.contains("entry name") && !message.contains("malformed")) throw e;
        }
        return new ZipFile(p.toFile(), Charset.forName("IBM437"));
    }

    static boolean isJunkPath(String path) {
        for (String part : path.split("/")) {
            if (part.equalsIgnoreCase("__MACOSX") || isJunkName(part)) return true;
        }
        return false;
    }

    static boolean isJunkName(String name) {
        return name.startsWith("._") || name.equals(".DS_Store") || name.equalsIgnoreCase("Thumbs.db") || name.equalsIgnoreCase("__MACOSX");
    }

    // ======================================================================
    //  Compiling
    // ======================================================================

    static final class Compiled {
        boolean ok, extrasUsed;
        final List<String> errors = new ArrayList<>();
        Map<String, Facts> facts = Map.of();
        final Map<String, String> classNames = new HashMap<>();   // lab class name -> binary name, e.g. io.github.x.Node
    }

    static Compiled compile(Sources src, Path classDir) throws IOException {
        String pkg = "";
        for (String cls : List.of("LinkedStack", "CircularQueue", "StackApps", "Node")) {
            Path p = src.files.get(cls);
            if (p != null) {
                pkg = packageOf(readSource(p));
                break;
            }
        }
        Map<String, String> sources = new LinkedHashMap<>();   // file name -> source code
        Set<String> studentFiles = new HashSet<>();            // the files whose rules are checked
        for (String cls : LAB_CLASSES) {
            Path p = src.files.get(cls);
            sources.put(cls + ".java", p != null ? readSource(p) : starterSource(cls, pkg));
            if (p != null) studentFiles.add(cls + ".java");
        }
        Compiled c = javac(sources, studentFiles, classDir);
        if (!c.ok && !src.extras.isEmpty()) {
            // Perhaps a lab file uses a class of the student's in another file: try again with those files.
            Map<String, String> more = new LinkedHashMap<>(sources);
            Set<String> moreStudentFiles = new HashSet<>(studentFiles);
            for (Path p : src.extras) {
                String name = p.getFileName().toString();
                if (!more.containsKey(name)) {
                    more.put(name, readSource(p));
                    moreStudentFiles.add(name);
                }
            }
            deleteContents(classDir);
            Compiled c2 = javac(more, moreStudentFiles, classDir);
            if (c2.ok) {
                c2.extrasUsed = true;
                return c2;
            }
            deleteContents(classDir);
        }
        return c;
    }

    static Compiled javac(Map<String, String> sources, Set<String> studentFiles, Path classDir) throws IOException {
        Compiled c = new Compiled();
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        List<JavaFileObject> units = new ArrayList<>();
        for (Map.Entry<String, String> e : sources.entrySet()) units.add(sourceFile(e.getKey(), e.getValue()));
        List<String> options = new ArrayList<>(List.of("-g", "-proc:none", "-nowarn", "-Xlint:none", "-Xmaxerrs", "100"));
        if (Runtime.version().feature() > 21) options.addAll(List.of("--release", "21"));   // as in the lab's pom.xml
        try (StandardJavaFileManager files = compiler.getStandardFileManager(diagnostics, Locale.ENGLISH, StandardCharsets.UTF_8)) {
            files.setLocation(StandardLocation.CLASS_OUTPUT, List.of(classDir.toFile()));
            files.setLocation(StandardLocation.CLASS_PATH, List.of(classDir.toFile()));   // see nothing else on the disk
            files.setLocation(StandardLocation.SOURCE_PATH, List.of());
            JavacTask task = (JavacTask) compiler.getTask(null, files, diagnostics, options, null, units);
            try {
                List<CompilationUnitTree> trees = new ArrayList<>();
                for (CompilationUnitTree u : task.parse()) trees.add(u);
                task.analyze();
                if (countErrors(diagnostics) == 0) {
                    c.facts = collectFacts(task, trees, studentFiles);   // before generate(), which empties the trees
                    task.generate();
                }
            } catch (RuntimeException | Error e) {
                c.errors.add("The compiler failed: " + oneLine(String.valueOf(e)));
            }
        }
        int shown = 0, total = 0;
        for (Diagnostic<? extends JavaFileObject> d : diagnostics.getDiagnostics()) {
            if (d.getKind() != Diagnostic.Kind.ERROR) continue;
            total++;
            if (shown >= 10) continue;
            shown++;
            String file = d.getSource() == null ? "" : fileName(d.getSource());
            StringBuilder s = new StringBuilder(file);
            if (d.getLineNumber() > 0) s.append(" line ").append(d.getLineNumber());
            s.append(": ").append(oneLine(d.getMessage(Locale.ENGLISH)));
            String code = sources.get(file);
            if (code != null && d.getLineNumber() > 0) {
                String[] lines = code.split("\\R", -1);
                if (d.getLineNumber() <= lines.length) s.append("\n        ").append(shorten(lines[(int) d.getLineNumber() - 1].trim(), 120));
            }
            c.errors.add(s.toString());
        }
        if (total > shown) c.errors.add("... and " + (total - shown) + " more error(s)");
        if (total == 0 && c.errors.isEmpty()) {
            try (Stream<Path> walk = Files.walk(classDir)) {
                for (Path p : walk.filter(f -> f.toString().endsWith(".class")).collect(Collectors.toList())) {
                    String binary = slashes(classDir.relativize(p)).replace('/', '.');
                    binary = binary.substring(0, binary.length() - ".class".length());
                    String simple = binary.substring(binary.lastIndexOf('.') + 1);
                    for (String cls : LAB_CLASSES) if (simple.equals(cls)) c.classNames.put(cls, binary);
                }
            }
            c.ok = true;
        }
        return c;
    }

    static int countErrors(DiagnosticCollector<JavaFileObject> diagnostics) {
        int n = 0;
        for (Diagnostic<? extends JavaFileObject> d : diagnostics.getDiagnostics()) if (d.getKind() == Diagnostic.Kind.ERROR) n++;
        return n;
    }

    static JavaFileObject sourceFile(String name, String code) {
        URI uri;
        try {
            uri = new URI("string", null, "/" + name, null);
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException(e);
        }
        return new SimpleJavaFileObject(uri, JavaFileObject.Kind.SOURCE) {
            @Override
            public CharSequence getCharContent(boolean ignoreEncodingErrors) {
                return code;
            }
        };
    }

    static String fileName(JavaFileObject f) {
        String name = f.getName();
        return name.substring(name.lastIndexOf('/') + 1);
    }

    static final Pattern PACKAGE_LINE = Pattern.compile("^\\s*package\\s+([\\w.]+)\\s*;", Pattern.MULTILINE);

    static String packageOf(String source) {
        Matcher m = PACKAGE_LINE.matcher(stripComments(source));
        return m.find() ? m.group(1) : "";
    }

    /** The grader's own Node, LinkedStack and CircularQueue for Part 3, compiled once per package. */
    static final Map<String, Path> GRADER_CLASSES_BY_PACKAGE = new HashMap<>();

    static Path graderClasses(Compiled c) throws IOException {
        String pkg = null;
        for (String cls : List.of("Node", "LinkedStack", "CircularQueue")) {
            String binary = c.classNames.get(cls);
            if (binary == null) return null;
            String p = binary.contains(".") ? binary.substring(0, binary.lastIndexOf('.')) : "";
            if (pkg != null && !pkg.equals(p)) return null;   // the lab classes are in different packages
            pkg = p;
        }
        Path dir = GRADER_CLASSES_BY_PACKAGE.get(pkg);
        if (dir != null) return dir;
        dir = Files.createDirectories(runDir.resolve("grader-classes-" + GRADER_CLASSES_BY_PACKAGE.size()));
        String line = pkg.isEmpty() ? "" : "package " + pkg + ";\n";
        Map<String, String> sources = new LinkedHashMap<>();
        sources.put("GraderNode.java", line + GRADER_NODE);
        sources.put("GraderLinkedStack.java", line + GRADER_LINKED_STACK);
        sources.put("GraderCircularQueue.java", line + GRADER_CIRCULAR_QUEUE);
        Compiled compiled = javac(sources, Set.of(), dir);
        if (!compiled.ok) throw new IllegalStateException("the grader's own classes do not compile: " + compiled.errors);
        GRADER_CLASSES_BY_PACKAGE.put(pkg, dir);
        return dir;
    }

    static String starterSource(String cls, String pkg) {
        String line = pkg.isEmpty() ? "" : "package " + pkg + ";\n\n";
        switch (cls) {
            case "Node": return line + STARTER_NODE;
            case "LinkedStack": return line + STARTER_LINKED_STACK;
            case "CircularQueue": return line + STARTER_CIRCULAR_QUEUE;
            default: return line + STARTER_STACK_APPS;
        }
    }

    // ======================================================================
    //  The lab rules, checked in the source code
    // ======================================================================

    /** What one method of the student's code does (or a class's field initializers, as "<fields>"). */
    static final class Facts {
        final String id;                                            // "LinkedStack#push(int)"
        final Map<Rule, String> breaks = new EnumMap<>(Rule.class);  // the first thing it does against each rule
        final Set<String> calls = new LinkedHashSet<>();            // ids of the student's methods it calls
        boolean usesLinkedStack;

        Facts(String id) {
            this.id = id;
        }
    }

    static Map<String, Facts> collectFacts(JavacTask task, List<CompilationUnitTree> units, Set<String> studentFiles) {
        Trees trees = Trees.instance(task);
        Types types = task.getTypes();
        Map<String, Facts> facts = new LinkedHashMap<>();
        Set<String> studentTypes = new HashSet<>();   // qualified names of the top-level classes in the student's files
        for (CompilationUnitTree u : units) {
            if (!studentFiles.contains(fileName(u.getSourceFile()))) continue;
            for (Tree t : u.getTypeDecls()) {
                Element e = trees.getElement(TreePath.getPath(u, t));
                if (e instanceof TypeElement) studentTypes.add(((TypeElement) e).getQualifiedName().toString());
            }
        }
        for (CompilationUnitTree u : units) {
            if (studentFiles.contains(fileName(u.getSourceFile()))) new RuleScanner(trees, types, u, facts, studentTypes).scan(u, null);
        }
        return facts;
    }

    /** Collects the Facts of each method: loops, calls, what it uses from java.util, and so on. */
    static final class RuleScanner extends TreePathScanner<Void, Void> {
        final Trees trees;
        final Types types;
        final CompilationUnitTree unit;
        final Map<String, Facts> facts;
        final Set<String> studentTypes;
        String current;   // id of the method being scanned, or null
        int inThrow;      // > 0 inside a throw statement

        RuleScanner(Trees trees, Types types, CompilationUnitTree unit, Map<String, Facts> facts, Set<String> studentTypes) {
            this.trees = trees;
            this.types = types;
            this.unit = unit;
            this.facts = facts;
            this.studentTypes = studentTypes;
        }

        @Override
        public Void visitClass(ClassTree node, Void p) {
            if (current != null) return super.visitClass(node, p);   // a local or anonymous class counts as part of its method
            Element e = trees.getElement(getCurrentPath());
            if (!(e instanceof TypeElement)) return null;
            String prefix = idPrefix((TypeElement) e);
            for (Tree member : node.getMembers()) {
                TreePath path = new TreePath(getCurrentPath(), member);
                if (member instanceof MethodTree) {
                    Element m = trees.getElement(path);
                    if (!(m instanceof ExecutableElement)) continue;
                    current = id((ExecutableElement) m);
                    Facts f = facts();
                    if (m.getKind() == ElementKind.CONSTRUCTOR) f.calls.add(prefix + "<fields>");   // field initializers run first
                } else if (member instanceof VariableTree) {
                    boolean isStatic = ((VariableTree) member).getModifiers().getFlags().contains(javax.lang.model.element.Modifier.STATIC);
                    current = prefix + (isStatic ? "<static>" : "<fields>");
                } else if (member instanceof BlockTree) {
                    current = prefix + (((BlockTree) member).isStatic() ? "<static>" : "<fields>");
                } else {
                    current = null;   // a nested class: visitClass handles it
                }
                scan(member, p);
                current = null;
            }
            return null;
        }

        Facts facts() {
            return facts.computeIfAbsent(current, Facts::new);
        }

        void found(Rule rule, String what, Tree where) {
            facts().breaks.putIfAbsent(rule, what + " (line " + line(where) + ")");
        }

        int line(Tree t) {
            long pos = trees.getSourcePositions().getStartPosition(unit, t);
            return pos < 0 ? 0 : (int) unit.getLineMap().getLineNumber(pos);
        }

        @Override
        public Void visitForLoop(ForLoopTree node, Void p) {
            if (current != null) found(Rule.CONSTANT_TIME, "uses a for loop", node);
            return super.visitForLoop(node, p);
        }

        @Override
        public Void visitEnhancedForLoop(EnhancedForLoopTree node, Void p) {
            if (current != null) found(Rule.CONSTANT_TIME, "uses a for-each loop", node);
            return super.visitEnhancedForLoop(node, p);
        }

        @Override
        public Void visitWhileLoop(WhileLoopTree node, Void p) {
            if (current != null) found(Rule.CONSTANT_TIME, "uses a while loop", node);
            return super.visitWhileLoop(node, p);
        }

        @Override
        public Void visitDoWhileLoop(DoWhileLoopTree node, Void p) {
            if (current != null) found(Rule.CONSTANT_TIME, "uses a do-while loop", node);
            return super.visitDoWhileLoop(node, p);
        }

        @Override
        public Void visitThrow(ThrowTree node, Void p) {
            inThrow++;
            try {
                return super.visitThrow(node, p);
            } finally {
                inThrow--;
            }
        }

        @Override
        public Void visitNewArray(NewArrayTree node, Void p) {
            if (current != null) found(Rule.ONLY_STACK_STORAGE, "creates an array", node);
            return super.visitNewArray(node, p);
        }

        @Override
        public Void visitMethodInvocation(MethodInvocationTree node, Void p) {
            if (current != null) {
                ExpressionTree select = node.getMethodSelect();
                Element e = trees.getElement(new TreePath(getCurrentPath(), select));
                if (e instanceof ExecutableElement) {
                    ExecutableElement m = (ExecutableElement) e;
                    called(m);
                    String owner = ((TypeElement) m.getEnclosingElement()).getQualifiedName().toString();
                    String name = m.getSimpleName().toString();
                    if (owner.equals("java.lang.System") && name.equals("arraycopy")) {
                        found(Rule.CONSTANT_TIME, "copies an array with System.arraycopy", node);
                    }
                    if (name.equals("clone") && select instanceof MemberSelectTree) {
                        TreePath target = new TreePath(new TreePath(getCurrentPath(), select), ((MemberSelectTree) select).getExpression());
                        TypeMirror t = trees.getTypeMirror(target);
                        if (t != null && t.getKind() == TypeKind.ARRAY) found(Rule.CONSTANT_TIME, "copies an array with clone()", node);
                    }
                    // String.format in an exception's message is not a way to write n in binary.
                    boolean message = inThrow > 0 && owner.equals("java.lang.String");
                    if (isConversion(owner, name, m.getParameters().size()) && !message) {
                        found(Rule.NO_CONVERSION, "calls " + owner.substring(owner.lastIndexOf('.') + 1) + "." + name, node);
                    }
                }
            }
            return super.visitMethodInvocation(node, p);
        }

        @Override
        public Void visitNewClass(NewClassTree node, Void p) {
            if (current != null) {
                Element e = trees.getElement(getCurrentPath());
                TypeElement made = null;
                if (e instanceof ExecutableElement) {
                    called((ExecutableElement) e);
                    made = (TypeElement) e.getEnclosingElement();
                } else {
                    Element t = trees.getElement(new TreePath(getCurrentPath(), node.getIdentifier()));
                    if (t instanceof TypeElement) made = (TypeElement) t;
                }
                if (made != null && isLabClass(made, "CircularQueue")) found(Rule.ONLY_STACK_STORAGE, "creates a new CircularQueue", node);
                if (made != null && isLabClass(made, "Node")) found(Rule.ONLY_STACK_STORAGE, "creates Nodes", node);
            }
            return super.visitNewClass(node, p);
        }

        @Override
        public Void visitMemberReference(MemberReferenceTree node, Void p) {
            if (current != null) {
                Element e = trees.getElement(getCurrentPath());
                if (e instanceof ExecutableElement) called((ExecutableElement) e);
                used(e, node);
            }
            return super.visitMemberReference(node, p);
        }

        @Override
        public Void visitIdentifier(IdentifierTree node, Void p) {
            if (current != null) used(trees.getElement(getCurrentPath()), node);
            return super.visitIdentifier(node, p);
        }

        @Override
        public Void visitMemberSelect(MemberSelectTree node, Void p) {
            if (current != null) used(trees.getElement(getCurrentPath()), node);
            return super.visitMemberSelect(node, p);
        }

        void called(ExecutableElement m) {
            TypeElement top = topLevel(m);
            if (top != null && studentTypes.contains(top.getQualifiedName().toString())) facts().calls.add(id(m));
        }

        /** A class, method, field or variable that the code uses. */
        void used(Element e, Tree where) {
            if (e == null || e instanceof PackageElement) return;
            if (e instanceof TypeElement) {
                typeUsed((TypeElement) e, where);
            } else if (e instanceof ExecutableElement) {
                if (e.getEnclosingElement() instanceof TypeElement) typeUsed((TypeElement) e.getEnclosingElement(), where);
            } else if (e instanceof VariableElement) {
                if (e.getKind() == ElementKind.FIELD || e.getKind() == ElementKind.ENUM_CONSTANT) {
                    if (e.getEnclosingElement() instanceof TypeElement) typeUsed((TypeElement) e.getEnclosingElement(), where);
                }
                variableTypeUsed(e.asType(), where);
            }
        }

        void variableTypeUsed(TypeMirror t, Tree where) {
            TypeMirror erased = types.erasure(t);
            if (erased.getKind() == TypeKind.DECLARED) {
                typeUsed((TypeElement) ((DeclaredType) erased).asElement(), where);
            } else if (erased.getKind() == TypeKind.ARRAY) {
                variableTypeUsed(((ArrayType) erased).getComponentType(), where);
            }
        }

        void typeUsed(TypeElement t, Tree where) {
            String name = t.getQualifiedName().toString();
            TypeElement top = topLevel(t);
            String pkg = top == null ? "" : packageName(top);
            if ((pkg.equals("java.util") || pkg.startsWith("java.util.")) && !name.equals("java.util.NoSuchElementException")) {
                found(Rule.NO_JAVA_UTIL, "uses " + name, where);
            }
            if (top != null && isLabClass(top, "LinkedStack")) facts().usesLinkedStack = true;
        }

        boolean isLabClass(TypeElement t, String cls) {
            return t.getSimpleName().contentEquals(cls) && t.getEnclosingElement() instanceof PackageElement
                    && !packageName(t).startsWith("java.");
        }

        /** "Owner#name(types)", with nested classes as "Owner#Inner.name(types)". */
        String id(ExecutableElement m) {
            StringBuilder s = new StringBuilder(idPrefix((TypeElement) m.getEnclosingElement()));
            s.append(m.getKind() == ElementKind.CONSTRUCTOR ? "<init>" : m.getSimpleName().toString()).append('(');
            List<String> params = new ArrayList<>();
            for (VariableElement v : m.getParameters()) params.add(simpleTypeName(types.erasure(v.asType())));
            return s.append(String.join(",", params)).append(')').toString();
        }

        String idPrefix(TypeElement type) {
            Deque<String> names = new ArrayDeque<>();
            Element e = type;
            while (e instanceof TypeElement) {
                names.addFirst(e.getSimpleName().toString());
                e = e.getEnclosingElement();
            }
            String owner = names.removeFirst();
            return owner + "#" + (names.isEmpty() ? "" : String.join(".", names) + ".");
        }

        static String simpleTypeName(TypeMirror t) {
            if (t.getKind() == TypeKind.DECLARED) return ((DeclaredType) t).asElement().getSimpleName().toString();
            if (t.getKind() == TypeKind.ARRAY) return simpleTypeName(((ArrayType) t).getComponentType()) + "[]";
            return t.toString();
        }

        static TypeElement topLevel(Element e) {
            TypeElement top = null;
            while (e != null && !(e instanceof PackageElement)) {
                if (e instanceof TypeElement) top = (TypeElement) e;
                e = e.getEnclosingElement();
            }
            return top;
        }

        static String packageName(TypeElement top) {
            Element e = top;
            while (e != null && !(e instanceof PackageElement)) e = e.getEnclosingElement();
            return e == null ? "" : ((PackageElement) e).getQualifiedName().toString();
        }

        static boolean isConversion(String owner, String name, int params) {
            switch (owner) {
                case "java.lang.Integer":
                case "java.lang.Long":
                    return name.equals("toBinaryString") || (params == 2 && (name.equals("toString") || name.equals("toUnsignedString")));
                case "java.lang.String":
                    return name.equals("format") || name.equals("formatted");
                case "java.math.BigInteger":
                    return name.equals("toString") && params == 1;
                default:
                    return false;
            }
        }
    }

    /** A lab rule that a method breaks, with what it does and where. */
    static final class RuleBreak {
        final Rule rule;
        final String text;

        RuleBreak(Rule rule, String why) {
            this.rule = rule;
            this.text = rule.title + ": " + why;
        }
    }

    /** For each graded method, the lab rules it breaks. */
    static List<List<RuleBreak>> ruleBreaks(Map<String, Facts> facts) {
        List<List<RuleBreak>> result = new ArrayList<>();
        for (int g = 0; g < GRADED.length; g++) {
            List<RuleBreak> list = new ArrayList<>();
            String start = GRADED[g].cls + "#" + GRADED[g].key;
            if (facts.containsKey(start)) {   // a missing method fails its checks anyway
                List<String> reach = reachable(start, facts);
                for (Rule rule : rulesFor(g)) {
                    String why = null;
                    if (rule == Rule.USES_STACK) {
                        if (reach.stream().noneMatch(m -> facts.get(m).usesLinkedStack)) why = "never uses a LinkedStack";
                    } else {
                        for (String m : reach) {
                            String b = facts.get(m).breaks.get(rule);
                            if (b != null) {
                                why = b + (m.equals(start) ? "" : " in " + shownMethod(m, start));
                                break;
                            }
                        }
                        if (why == null && rule == Rule.CONSTANT_TIME) {
                            for (String m : reach) {
                                if (reachable(m, facts, true).contains(m)) {
                                    why = (m.equals(start) ? "calls itself" : shownMethod(m, start) + " calls itself") + " (recursion)";
                                    break;
                                }
                            }
                        }
                    }
                    if (why != null) list.add(new RuleBreak(rule, why));
                }
            }
            result.add(list);
        }
        return result;
    }

    static List<String> reachable(String start, Map<String, Facts> facts) {
        return reachable(start, facts, false);
    }

    /**
     * The student's methods that start can run, in breadth-first order: methods of its own class,
     * Node and helper classes count; another lab class's methods do not (StackApps is meant to call
     * LinkedStack). With onlyCallees, start itself is included only if it can call itself again.
     */
    static List<String> reachable(String start, Map<String, Facts> facts, boolean onlyCallees) {
        String owner = start.substring(0, start.indexOf('#'));
        List<String> order = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        Deque<String> todo = new ArrayDeque<>();
        if (onlyCallees) {
            todo.addAll(facts.get(start).calls);
        } else {
            todo.add(start);
        }
        while (!todo.isEmpty()) {
            String m = todo.removeFirst();
            if (!facts.containsKey(m) || !seen.add(m)) continue;
            String mOwner = m.substring(0, m.indexOf('#'));
            if (!mOwner.equals(owner) && STUDENT_CLASSES.contains(mOwner)) continue;
            order.add(m);
            todo.addAll(facts.get(m).calls);
        }
        return order;
    }

    static String shownMethod(String id, String start) {
        String owner = id.substring(0, id.indexOf('#'));
        String rest = id.substring(id.indexOf('#') + 1);
        if (rest.endsWith("<fields>")) rest = rest.replace("<fields>", "the field declarations");
        if (rest.contains("<init>")) rest = rest.replace("<init>", owner);
        return owner.equals(start.substring(0, start.indexOf('#'))) ? rest : owner + "." + rest;
    }

    // ======================================================================
    //  Running the checks in a separate JVM (the grader's side)
    // ======================================================================

    static final String TEST_JVM_FLAG = "--run-tests";   // internal: starts the test JVM
    static final String TAG = "@@lab4grader@@";         // marks the test JVM's messages to the grader

    /** Makes sure a test JVM can start, so that a set-up problem shows up once, not once per student. */
    static void checkTestJvm() {
        try {
            String nonce = nonce();
            JvmRun run = startTestJvm(runDir, List.of(nonce, "--ping"), 60_000, nonce);
            if (run.lines.contains("READY")) return;
            System.err.println("Could not start a separate JVM to run the checks." + (run.errors.isEmpty() ? "" : " It said: " + run.errors));
        } catch (Exception e) {
            System.err.println("Could not start a separate JVM to run the checks: " + e);
        }
        System.err.println("Compile the grader with  javac Lab4Grader.java  and run it with  java Lab4Grader ...");
        System.exit(1);
    }

    /** The folder (or jar) holding this grader's classes, compiling them first if the grader was started from its source file. */
    static Path findGraderClasspath() throws Exception {
        CodeSource code = Lab4Grader.class.getProtectionDomain().getCodeSource();
        Path self = null;
        try {
            if (code != null && code.getLocation() != null) self = Paths.get(code.getLocation().toURI());
        } catch (RuntimeException e) {
            // not a file location
        }
        if (self != null && self.toString().endsWith(".jar")) return self;
        if (self != null && Files.isRegularFile(self.resolve(Lab4Grader.class.getName() + ".class"))) return self;
        // Started as "java Lab4Grader.java": compile it once, so that each test JVM starts quickly.
        List<Path> places = new ArrayList<>();
        if (self != null) places.add(self.toString().endsWith(".java") ? self : self.resolve("Lab4Grader.java"));
        String command = System.getProperty("sun.java.command", "").trim();
        if (command.split("\\s+")[0].endsWith(".java")) places.add(Paths.get(command.split("\\s+")[0]));
        places.add(Paths.get("Lab4Grader.java"));
        Path source = places.stream().filter(Files::isRegularFile).findFirst()
                .orElseThrow(() -> new IllegalStateException("cannot find Lab4Grader.java; compile it with  javac Lab4Grader.java  first"));
        Path dir = Files.createDirectories(runDir.resolve("grader"));
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        int status = compiler.run(null, null, null, "-nowarn", "-d", dir.toString(), source.toString());
        if (status != 0) throw new IllegalStateException("cannot compile " + source);
        return dir;
    }

    static List<String> testJvmCommand() {
        String java = Paths.get(System.getProperty("java.home"), "bin", isWindows() ? "java.exe" : "java").toString();
        return new ArrayList<>(List.of(java, "-Xmx256m", "-XX:+IgnoreUnrecognizedVMOptions", "-XX:+UseSerialGC",
                "-XX:TieredStopAtLevel=1", "-Djava.awt.headless=true", "-cp", graderClasspath.toString(),
                Lab4Grader.class.getName(), TEST_JVM_FLAG));
    }

    static String nonce() {
        return Long.toHexString(new SecureRandom().nextLong() & Long.MAX_VALUE);
    }

    /** Starts a test JVM with the given arguments and waits (at most timeLimitMs) for it to finish. */
    static JvmRun startTestJvm(Path workDir, List<String> args, long timeLimitMs, String nonce) throws Exception {
        List<String> command = testJvmCommand();
        command.addAll(args);
        Path out = workDir.resolve("test-jvm-out.txt");
        Path err = workDir.resolve("test-jvm-err.txt");
        Process process = new ProcessBuilder(command).directory(workDir.toFile())
                .redirectOutput(out.toFile()).redirectError(err.toFile()).start();
        currentTestJvm = process;
        process.getOutputStream().close();
        JvmRun run = new JvmRun();
        run.finished = process.waitFor(timeLimitMs, TimeUnit.MILLISECONDS);
        if (!run.finished) {
            process.destroyForcibly();
            process.waitFor(10, TimeUnit.SECONDS);
        }
        currentTestJvm = null;
        String tag = TAG + nonce + " ";
        for (String line : readLines(out)) {
            if (line.startsWith(tag)) run.lines.add(line.substring(tag.length()));
        }
        run.errors = readLines(err).stream().filter(line -> !line.startsWith("Picked up ")).collect(Collectors.joining(" ")).trim();
        return run;
    }

    /**
     * Runs every check in test JVMs. A check passes if any of its attempts (modes) passes. If a test
     * JVM stops part-way (System.exit, an infinite loop), the attempt it was running fails and a new
     * test JVM carries on from the next attempt.
     */
    static RunResult runChecks(Path work, Path classDir, Path graderDir, Map<String, String> classNames) throws Exception {
        int n = CHECKS.size();
        RunResult result = new RunResult();
        int[] next = new int[n];             // the next attempt (mode index) to run for each check
        boolean[] finished = new boolean[n];
        String names = classNames.entrySet().stream().map(e -> e.getKey() + "=" + e.getValue()).collect(Collectors.joining(";"));
        for (int runs = 0; ; runs++) {
            List<String> todo = new ArrayList<>();
            int attemptsLeft = 0;
            for (int i = 0; i < n; i++) {
                if (finished[i]) continue;
                todo.add(next[i] == 0 ? String.valueOf(i) : i + "@" + next[i]);
                attemptsLeft += CHECKS.get(i).modes.length - next[i];
            }
            if (todo.isEmpty()) break;
            if (runs > 400) {
                for (int i = 0; i < n; i++) if (!finished[i]) result.attempt(i, next[i], false, "not run: too many test JVMs stopped early", false);
                break;
            }
            String nonce = nonce();
            JvmRun run = startTestJvm(work, List.of(nonce, classDir.toString(), graderDir == null ? "-" : graderDir.toString(),
                    names.isEmpty() ? "-" : names, String.join(",", todo)), 20_000 + attemptsLeft * (TIME_LIMIT_MS + 500), nonce);

            boolean ready = false, done = false;
            int[] running = null;    // {check, mode} started but not reported
            boolean timedOut = false;
            for (String line : run.lines) {
                String[] w = line.split(" ", 4);
                try {
                    switch (w[0]) {
                        case "READY": ready = true; break;
                        case "DONE": done = true; break;
                        case "NOTE": result.notes.add(line.substring(5)); break;
                        case "START": running = new int[]{Integer.parseInt(w[1]), Integer.parseInt(w[2])}; break;
                        case "TIMEOUT": timedOut = true; break;
                        case "ATTEMPT": {
                            int id = Integer.parseInt(w[1]), mode = Integer.parseInt(w[2]);
                            boolean passed = w[3].startsWith("PASS"), setup = w[3].startsWith("SETUP");
                            String message = passed ? "" : w[3].substring(Math.min(setup ? 6 : 5, w[3].length()));
                            result.attempt(id, mode, passed, message, setup);
                            if (passed || mode + 1 >= CHECKS.get(id).modes.length) finished[id] = true;
                            next[id] = mode + 1;
                            running = null;
                            break;
                        }
                        default: break;
                    }
                } catch (RuntimeException e) {
                    // not one of our lines; ignore it
                }
            }
            if (!ready) {
                String why = run.errors.isEmpty() ? "the test JVM did not start" : run.errors;
                for (int i = 0; i < n; i++) if (!finished[i]) result.attempt(i, next[i], false, "could not run the checks: " + shorten(why, 300), false);
                break;
            }
            if (done) continue;
            if (running == null) {   // stopped between attempts: count it against the next one, so that grading moves on
                for (int i = 0; i < n; i++) {
                    if (!finished[i]) {
                        running = new int[]{i, next[i]};
                        break;
                    }
                }
                if (running == null) continue;
            }
            int id = running[0], mode = running[1];
            boolean hung = timedOut || !run.finished;
            result.attempt(id, mode, false, hung
                    ? "did not finish within " + seconds(TIME_LIMIT_MS) + " (an infinite loop?)"
                    : "stopped the test JVM (does the code call System.exit()?)" + (run.errors.isEmpty() ? "" : " " + shorten(run.errors, 200)), false);
            (hung ? result.timedOut : result.stopped).add(CHECKS.get(id).graded);
            next[id] = mode + 1;
            if (next[id] >= CHECKS.get(id).modes.length) finished[id] = true;
        }
        return result;
    }

    // ======================================================================
    //  The test JVM
    // ======================================================================

    /**
     * Arguments: TEST_JVM_FLAG nonce studentClassDir graderClassDir|- Name=binary;... checks
     * where checks is a comma-separated list of check numbers, each with an optional @mode to start from.
     */
    static void testJvmMain(String[] args) throws Exception {
        PrintStream toGrader = new PrintStream(new FileOutputStream(FileDescriptor.out), true, "UTF-8");
        String tag = TAG + args[1] + " ";
        if (args.length == 3 && args[2].equals("--ping")) {
            toGrader.println(tag + "READY");
            toGrader.flush();
            Runtime.getRuntime().halt(0);
        }
        Lab.studentDir = Paths.get(args[2]);
        Lab.graderDir = args[3].equals("-") ? null : Paths.get(args[3]);
        Map<String, String> names = new HashMap<>();
        if (!args[4].equals("-")) {
            for (String pair : args[4].split(";")) names.put(pair.substring(0, pair.indexOf('=')), pair.substring(pair.indexOf('=') + 1));
        }
        Lab.classNames = names;
        try (Stream<Path> walk = Files.walk(Lab.studentDir)) {
            for (Path p : walk.filter(f -> f.toString().endsWith(".class")).collect(Collectors.toList())) {
                String binary = slashes(Lab.studentDir.relativize(p)).replace('/', '.');
                STUDENT_CLASS_NAMES.add(binary.substring(0, binary.length() - ".class".length()));
            }
        }
        Lab.notes = text -> toGrader.println(tag + "NOTE " + oneLine(text));

        // Hide anything the student's code prints, and give it an empty System.in.
        PrintStream nowhere = new PrintStream(OutputStream.nullOutputStream());
        System.setOut(nowhere);
        System.setErr(nowhere);
        System.setIn(new ByteArrayInputStream(new byte[0]));

        Watchdog watchdog = new Watchdog(toGrader, tag);
        watchdog.start();
        toGrader.println(tag + "READY");
        for (String item : args[5].split(",")) {
            int at = item.indexOf('@');
            Check check = CHECKS.get(Integer.parseInt(at < 0 ? item : item.substring(0, at)));
            for (int m = at < 0 ? 0 : Integer.parseInt(item.substring(at + 1)); m < check.modes.length; m++) {
                toGrader.println(tag + "START " + check.id + " " + m);
                watchdog.arm();
                Fail failure = attempt(check, check.modes[m]);
                watchdog.disarm();
                toGrader.println(tag + "ATTEMPT " + check.id + " " + m + " " + (failure == null ? "PASS"
                        : (failure.setup ? "SETUP " : "FAIL ") + shorten(oneLine(failure.getMessage()), 700)));
                if (failure == null) break;
            }
        }
        toGrader.println(tag + "DONE");
        toGrader.flush();
        Runtime.getRuntime().halt(0);   // stop now, even if the student's code started threads
    }

    /** Runs one attempt at a check. Returns null if it passed, or what went wrong. */
    static Fail attempt(Check check, Mode mode) {
        try (Lab lab = new Lab(mode)) {
            check.body.run(lab);
            return null;
        } catch (Fail f) {
            return f;
        } catch (Throwable t) {
            return new Fail("the check could not finish: " + describe(t));
        }
    }

    /** Stops the test JVM if an attempt runs longer than TIME_LIMIT_MS. */
    static final class Watchdog extends Thread {
        private final PrintStream toGrader;
        private final String tag;
        private long deadline;
        private boolean armed;

        Watchdog(PrintStream toGrader, String tag) {
            this.toGrader = toGrader;
            this.tag = tag;
            setDaemon(true);
            setName("lab4-grader-watchdog");
        }

        synchronized void arm() {
            deadline = System.nanoTime() + TIME_LIMIT_MS * 1_000_000L;
            armed = true;
            notifyAll();
        }

        synchronized void disarm() {
            armed = false;
        }

        @Override
        public synchronized void run() {
            try {
                while (true) {
                    if (!armed) {
                        wait();
                        continue;
                    }
                    long left = deadline - System.nanoTime();
                    if (left > 0) {
                        wait(Math.max(1, left / 1_000_000L));
                        continue;
                    }
                    toGrader.println(tag + "TIMEOUT");
                    toGrader.flush();
                    Runtime.getRuntime().halt(0);
                }
            } catch (InterruptedException e) {
                // the test JVM is ending
            }
        }
    }

    // ======================================================================
    //  What a check can use (the test JVM's side)
    // ======================================================================

    static final Class<?>[] NONE = {};
    static final Class<?>[] INT = {int.class};
    static final Set<String> STUDENT_CLASS_NAMES = new HashSet<>();   // binary names of the student's classes

    /** One attempt's view of the submission: its classes, loaded afresh, and ways to use them. */
    static final class Lab implements AutoCloseable {
        static Path studentDir, graderDir;
        static Map<String, String> classNames = Map.of();
        static Consumer<String> notes = s -> { };
        static Mode currentMode;   // the mode of the attempt that is running

        final Mode mode;
        private final URLClassLoader loader;
        private final Map<String, Class<?>> loaded = new HashMap<>();
        private final Map<String, Method> methods = new HashMap<>();

        Lab(Mode mode) throws IOException {
            this.mode = mode;
            currentMode = mode;
            List<URL> urls = new ArrayList<>();
            if (mode == Mode.GRADER_CLASSES) {
                if (graderDir == null) throw Fail.setup("the grader's LinkedStack and CircularQueue cannot be used with this submission");
                urls.add(graderDir.toUri().toURL());   // first, so that its LinkedStack and CircularQueue win
            }
            urls.add(studentDir.toUri().toURL());
            loader = new URLClassLoader(urls.toArray(new URL[0]), ClassLoader.getPlatformClassLoader());
        }

        Class<?> cls(String simpleName) {
            Class<?> c = loaded.get(simpleName);
            if (c != null) return c;
            String binary = classNames.get(simpleName);
            if (binary == null) throw new Fail("there is no class named " + simpleName);
            try {
                c = Class.forName(binary, true, loader);
            } catch (ExceptionInInitializerError e) {
                throw new Fail("loading class " + simpleName + " threw " + describe(e.getCause() != null ? e.getCause() : e));
            } catch (ClassNotFoundException | LinkageError e) {
                throw new Fail("could not load class " + simpleName + " (" + oneLine(String.valueOf(e)) + ")", mode == Mode.GRADER_CLASSES);
            }
            loaded.put(simpleName, c);
            return c;
        }

        Outcome construct(Class<?> c, String label, Class<?>[] types, Object... args) {
            Constructor<?> k;
            try {
                k = c.getDeclaredConstructor(types);
                k.setAccessible(true);
            } catch (NoSuchMethodException e) {
                throw new Fail("there is no constructor " + label.replace("new ", "").replaceAll("\\(.*\\)", "") + "(" + typeList(types) + ")");
            } catch (RuntimeException | LinkageError e) {
                throw new Fail("could not use the constructor " + label + " (" + oneLine(String.valueOf(e)) + ")");
            }
            try {
                return Outcome.returned(k.newInstance(args), false);
            } catch (InvocationTargetException e) {
                return Outcome.threw(e.getCause() != null ? e.getCause() : e);
            } catch (ExceptionInInitializerError e) {
                return Outcome.threw(e.getCause() != null ? e.getCause() : e);
            } catch (InstantiationException | IllegalAccessException | IllegalArgumentException e) {
                throw new Fail("could not call " + label + " (" + oneLine(String.valueOf(e)) + ")");
            }
        }

        Outcome call(Object target, Class<?> c, String name, Class<?>[] types, Object... args) {
            Method m = method(c, name, types);
            boolean isStatic = java.lang.reflect.Modifier.isStatic(m.getModifiers());
            try {
                return Outcome.returned(m.invoke(isStatic ? null : target, args), m.getReturnType() == void.class);
            } catch (InvocationTargetException e) {
                return Outcome.threw(e.getCause() != null ? e.getCause() : e);
            } catch (ExceptionInInitializerError e) {
                return Outcome.threw(e.getCause() != null ? e.getCause() : e);
            } catch (IllegalAccessException | IllegalArgumentException | NullPointerException e) {
                throw new Fail("could not call " + name + " (" + oneLine(String.valueOf(e)) + ")");
            }
        }

        Method method(Class<?> c, String name, Class<?>[] types) {
            String key = c.getName() + "#" + name + Arrays.toString(types);
            Method m = methods.get(key);
            if (m != null) return m;
            Graded g = graded(c.getSimpleName(), name);
            try {
                m = c.getDeclaredMethod(name, types);
            } catch (NoSuchMethodException e) {
                throw new Fail(c.getSimpleName() + " has no method " + name + "(" + typeList(types) + ")"
                        + (g == null ? "" : "; it should be: " + g.declaration) + similarMethods(c, name));
            } catch (LinkageError e) {
                throw new Fail("could not read the methods of " + c.getSimpleName() + " (" + oneLine(String.valueOf(e)) + ")");
            }
            if (g != null) {
                if (g.isStatic() && !java.lang.reflect.Modifier.isStatic(m.getModifiers())) {
                    throw new Fail(name + " is not static; it should be: " + g.declaration);
                }
                if (!m.getReturnType().getSimpleName().equals(g.returnType)) {
                    notes.accept(c.getSimpleName() + "." + name + " returns " + m.getReturnType().getSimpleName()
                            + ", but the README says " + g.returnType + "; it was graded anyway.");
                }
            }
            m.setAccessible(true);
            methods.put(key, m);
            return m;
        }

        Field field(Class<?> c, String name, Class<?> type) {
            Field f;
            try {
                f = c.getDeclaredField(name);
            } catch (NoSuchFieldException e) {
                throw Fail.setup(c.getSimpleName() + " has no field named " + name);
            }
            if (f.getType() != type) {
                throw Fail.setup("the field " + name + " is a " + f.getType().getSimpleName() + ", not a " + type.getSimpleName());
            }
            if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) throw Fail.setup("the field " + name + " is static");
            try {
                f.setAccessible(true);
            } catch (RuntimeException e) {
                throw Fail.setup("cannot use the field " + name + " (" + e + ")");
            }
            return f;
        }

        Object get(Field f, Object o) {
            try {
                return f.get(o);
            } catch (IllegalAccessException | RuntimeException e) {
                throw Fail.setup("cannot read the field " + f.getName());
            }
        }

        int getInt(Field f, Object o) {
            return (Integer) get(f, o);
        }

        void set(Field f, Object o, Object value) {
            try {
                f.set(o, value);
            } catch (IllegalAccessException | RuntimeException e) {
                throw Fail.setup("cannot set the field " + f.getName());
            }
        }

        /** new Node(data, next), or a Node built field by field if that constructor is gone. */
        Object newNode(int data, Object next) {
            Class<?> node = cls("Node");
            try {
                Constructor<?> k = node.getDeclaredConstructor(int.class, node);
                k.setAccessible(true);
                return k.newInstance(data, next);
            } catch (NoSuchMethodException e) {
                Object n = allocate(node);
                set(field(node, "data", int.class), n, data);
                set(field(node, "next", node), n, next);
                return n;
            } catch (InvocationTargetException e) {
                throw Fail.setup("new Node(" + data + ", ...) threw " + describe(e.getCause()));
            } catch (ReflectiveOperationException | RuntimeException e) {
                throw Fail.setup("could not make a Node (" + oneLine(String.valueOf(e)) + ")");
            }
        }

        /** An object made without running any constructor. */
        static Object allocate(Class<?> c) {
            try {
                Class<?> unsafeClass = Class.forName("sun.misc.Unsafe");
                Field f = unsafeClass.getDeclaredField("theUnsafe");
                f.setAccessible(true);
                return unsafeClass.getMethod("allocateInstance", Class.class).invoke(f.get(null), c);
            } catch (Throwable e) {
                throw Fail.setup("could not make a " + c.getSimpleName() + " without its constructor (" + oneLine(String.valueOf(e)) + ")");
            }
        }

        static Graded graded(String cls, String name) {
            for (Graded g : GRADED) if (g.cls.equals(cls) && g.name.equals(name)) return g;
            return null;
        }

        static String similarMethods(Class<?> c, String name) {
            List<String> similar = new ArrayList<>();
            try {
                for (Method m : c.getDeclaredMethods()) {
                    if (m.getName().equalsIgnoreCase(name)) {
                        similar.add(m.getReturnType().getSimpleName() + " " + m.getName() + "(" + typeList(m.getParameterTypes()) + ")");
                    }
                }
            } catch (LinkageError e) {
                // cannot list them; say nothing more
            }
            return similar.isEmpty() ? "" : " (found: " + String.join(", ", similar) + ")";
        }

        @Override
        public void close() throws IOException {
            loader.close();
        }
    }

    /** A LinkedStack of the student's, used through its fields or through its public methods. */
    static final class StackUnderTest {
        final Lab lab;
        final Class<?> cls;
        final Object obj;
        private Field top, size, data, next;

        StackUnderTest(Lab lab) {
            this.lab = lab;
            cls = lab.cls("LinkedStack");
            Outcome o = lab.construct(cls, "new LinkedStack()", NONE);
            if (o.thrown != null) throw new Fail("new LinkedStack() threw " + describe(o.thrown));
            obj = o.value;
        }

        Outcome call(Op op) {
            return op.hasArg ? lab.call(obj, cls, op.name, INT, op.arg) : lab.call(obj, cls, op.name, NONE);
        }

        /** Calls the student's method and checks what it did, then adds the call to the story. */
        void publicCall(Op op, Expect e, Story story) {
            story.check(op.label(), call(op), e);
            story.step(op.label());
        }

        private void findFields() {
            if (top != null) return;
            Class<?> node = lab.cls("Node");
            top = lab.field(cls, "top", node);
            size = lab.field(cls, "size", int.class);
            data = lab.field(node, "data", int.class);
            next = lab.field(node, "next", node);
        }

        void setFields(Collection<Integer> topFirst) {
            findFields();
            List<Integer> values = new ArrayList<>(topFirst);
            Object n = null;
            for (int i = values.size() - 1; i >= 0; i--) n = lab.newNode(values.get(i), n);
            lab.set(top, obj, n);
            lab.set(size, obj, values.size());
        }

        /** Does a set-up call on the fields, as a correct LinkedStack would. */
        void simulate(Op op) {
            findFields();
            Object t = lab.get(top, obj);
            int s = lab.getInt(size, obj);
            if (op.name.equals("push")) {
                lab.set(top, obj, lab.newNode(op.arg, t));
                lab.set(size, obj, s + 1);
            } else if (op.name.equals("pop")) {
                if (t == null) throw Fail.setup("top is null, but the stack should not be empty here");
                lab.set(top, obj, lab.get(next, t));
                lab.set(size, obj, s - 1);
            }
        }

        void checkFields(Deque<Integer> model, Story story) {
            findFields();
            List<Integer> expected = new ArrayList<>(model);
            List<Integer> actual = new ArrayList<>();
            Object n = lab.get(top, obj);
            while (n != null && actual.size() <= expected.size() + 2) {
                actual.add(lab.getInt(data, n));
                n = lab.get(next, n);
            }
            boolean more = n != null;
            int s = lab.getInt(size, obj);
            if (!actual.equals(expected) || more || s != expected.size()) {
                throw story.fail("afterwards " + showNodes(actual, more) + " and size = " + s + ", but it should be "
                        + showNodes(expected, false) + " and size = " + expected.size());
            }
        }

        void checkByPopping(Deque<Integer> model, Story story) {
            story.check("afterwards size()", lab.call(obj, cls, "size", NONE), Expect.value(model.size()));
            List<Integer> expected = new ArrayList<>(model);
            List<Integer> got = new ArrayList<>();
            for (int i = 0; i < expected.size(); i++) {
                Outcome o = lab.call(obj, cls, "pop", NONE);
                if (o.thrown != null) throw story.fail("afterwards pop() threw " + describe(o.thrown) + " after giving " + showValues(got));
                got.add(asInt(o.value, "pop()", story));
            }
            if (!got.equals(expected)) {
                throw story.fail("afterwards popping everything gave " + showValues(got) + ", but it should give " + showValues(expected));
            }
        }
    }

    /** A CircularQueue (the student's or the grader's), used through its fields or through its public methods. */
    static final class QueueUnderTest {
        static final int EMPTY_SLOT = -999_999_999;   // what the grader puts in the unused slots of the array

        final Lab lab;
        final Class<?> cls;
        final Object obj;
        final int capacity;
        private Field data, front, count;

        private QueueUnderTest(Lab lab, Class<?> cls, Object obj, int capacity) {
            this.lab = lab;
            this.cls = cls;
            this.obj = obj;
            this.capacity = capacity;
        }

        /** new CircularQueue(capacity), which must not throw. */
        static QueueUnderTest construct(Lab lab, int capacity) {
            Class<?> cls = lab.cls("CircularQueue");
            String label = "new CircularQueue(" + capacity + ")";
            Outcome o = lab.construct(cls, label, INT, capacity);
            if (o.thrown != null) throw new Fail(label + " threw " + describe(o.thrown));
            return new QueueUnderTest(lab, cls, o.value, capacity);
        }

        /** A queue whose fields are set directly. It is made with the student's constructor, or without it if that throws. */
        static QueueUnderTest fromFields(Lab lab, QueueStart start) {
            Class<?> cls = lab.cls("CircularQueue");
            Outcome o = lab.construct(cls, "new CircularQueue(" + start.capacity + ")", INT, start.capacity);
            Object q = o.thrown == null && o.value != null ? o.value : Lab.allocate(cls);
            QueueUnderTest t = new QueueUnderTest(lab, cls, q, start.capacity);
            t.findFields();
            int[] array = new int[start.capacity];
            Arrays.fill(array, EMPTY_SLOT);
            for (int i = 0; i < start.values.length; i++) array[(start.front + i) % start.capacity] = start.values[i];
            lab.set(t.data, q, array);
            lab.set(t.front, q, start.front);
            lab.set(t.count, q, start.values.length);
            return t;
        }

        /**
         * A queue made with public methods only: new CircularQueue(capacity), enqueue/dequeue pairs to
         * move the front to start.front, then the values. With story == null, a failure says only that
         * the queue could not be set up.
         */
        static QueueUnderTest fromPublicMethods(Lab lab, QueueStart start, Story story) {
            Story s = story != null ? story : new Story("");
            String label = "new CircularQueue(" + start.capacity + ")";
            try {
                Class<?> cls = lab.cls("CircularQueue");
                Outcome o = lab.construct(cls, label, INT, start.capacity);
                if (o.thrown != null) throw s.fail(label + " threw " + describe(o.thrown));
                s.step(label);
                QueueUnderTest t = new QueueUnderTest(lab, cls, o.value, start.capacity);
                for (int i = 0; i < start.front; i++) {
                    t.publicCall(enqueue(0), Expect.nothing(), s);
                    t.publicCall(dequeue(), Expect.value(0), s);
                }
                for (int v : start.values) t.publicCall(enqueue(v), Expect.nothing(), s);
                return t;
            } catch (Fail f) {
                if (story != null) throw f;
                throw new Fail("could not set up the queue " + showValues(start.values) + " with CircularQueue's public methods: " + f.getMessage());
            }
        }

        Outcome call(Op op) {
            return op.hasArg ? lab.call(obj, cls, op.name, INT, op.arg) : lab.call(obj, cls, op.name, NONE);
        }

        void publicCall(Op op, Expect e, Story story) {
            story.check(op.label(), call(op), e);
            story.step(op.label());
        }

        private void findFields() {
            if (data != null) return;
            data = lab.field(cls, "data", int[].class);
            front = lab.field(cls, "front", int.class);
            count = lab.field(cls, "count", int.class);
        }

        /** Does a set-up call on the fields, as a correct CircularQueue would. */
        void simulate(Op op) {
            findFields();
            int[] array = (int[]) lab.get(data, obj);
            if (array == null) throw Fail.setup("data is null");
            int f = lab.getInt(front, obj), n = lab.getInt(count, obj);
            if (op.name.equals("enqueue")) {
                array[(f + n) % array.length] = op.arg;
                lab.set(count, obj, n + 1);
            } else if (op.name.equals("dequeue")) {
                lab.set(front, obj, (f + 1) % array.length);
                lab.set(count, obj, n - 1);
            }
        }

        void checkFields(Deque<Integer> model, Story story) {
            findFields();
            Object d = lab.get(data, obj);
            int f = lab.getInt(front, obj), n = lab.getInt(count, obj);
            if (d == null) throw story.fail("afterwards data is null");
            int[] array = (int[]) d;
            if (array.length != capacity) throw story.fail("afterwards data.length is " + array.length + ", but the capacity is " + capacity);
            if (n < 0 || n > capacity) throw story.fail("afterwards count = " + n + ", which is not between 0 and the capacity " + capacity);
            if (f < 0 || f >= capacity) throw story.fail("afterwards front = " + f + ", which is not an index of the array (0 to " + (capacity - 1) + ")");
            List<Integer> actual = new ArrayList<>();
            for (int i = 0; i < n; i++) actual.add(array[(f + i) % capacity]);
            List<Integer> expected = new ArrayList<>(model);
            if (!actual.equals(expected)) {
                throw story.fail("afterwards the queue holds " + showValues(actual).replace(String.valueOf(EMPTY_SLOT), "_")
                        + " (" + showArray(array, f, n) + "), but it should hold " + showValues(expected));
            }
        }

        /** The checks on a new queue's fields. */
        void checkNew(String label) {
            findFields();
            Object d = lab.get(data, obj);
            if (d == null) throw new Fail(label + " leaves data null; the constructor must create the array");
            int[] array = (int[]) d;
            int f = lab.getInt(front, obj), n = lab.getInt(count, obj);
            if (array.length != capacity) throw new Fail(label + " makes data.length " + array.length + ", but it should be " + capacity);
            if (n != 0) throw new Fail(label + " sets count to " + n + ", but a new queue is empty (count = 0)");
            if (f < 0 || f >= capacity) throw new Fail(label + " sets front to " + f + ", which is not an index of the array (0 to " + (capacity - 1) + ")");
        }

        void checkByDequeuing(Deque<Integer> model, Story story, String name) {
            String size = name == null ? "size()" : name + ".size()";
            String dequeue = name == null ? "dequeue()" : name + ".dequeue()";
            story.check("afterwards " + size, lab.call(obj, cls, "size", NONE), Expect.value(model.size()));
            List<Integer> expected = new ArrayList<>(model);
            List<Integer> got = new ArrayList<>();
            for (int i = 0; i < expected.size(); i++) {
                Outcome o = lab.call(obj, cls, "dequeue", NONE);
                if (o.thrown != null) throw story.fail("afterwards " + dequeue + " threw " + describe(o.thrown) + " after giving " + showValues(got));
                got.add(asInt(o.value, dequeue, story));
            }
            if (!got.equals(expected)) {
                throw story.fail("afterwards dequeuing everything gave " + showValues(got) + ", but it should give " + showValues(expected));
            }
        }
    }

    static int asInt(Object value, String label, Story story) {
        if (value instanceof Number) return ((Number) value).intValue();
        throw story.fail(label + " returned " + show(value) + ", which is not an int");
    }

    /**
     * A check failed; the message says why. A set-up failure is one where the grader could not use
     * the code the way that attempt needs (a field is missing, say), so the report prefers another
     * attempt's message.
     */
    static final class Fail extends RuntimeException {
        private static final long serialVersionUID = 1L;
        final boolean setup;

        Fail(String message) {
            this(message, false);
        }

        Fail(String message, boolean setup) {
            super(message, null, false, false);
            this.setup = setup;
        }

        static Fail setup(String message) {
            return new Fail(message, true);
        }
    }

    /** What a call to the student's code did: returned (a value, or nothing), or threw. */
    static final class Outcome {
        final Object value;
        final boolean returnsNothing;
        final Throwable thrown;

        private Outcome(Object value, boolean returnsNothing, Throwable thrown) {
            this.value = value;
            this.returnsNothing = returnsNothing;
            this.thrown = thrown;
        }

        static Outcome returned(Object value, boolean returnsNothing) {
            return new Outcome(value, returnsNothing, null);
        }

        static Outcome threw(Throwable t) {
            return new Outcome(null, false, t);
        }
    }

    /** What a call should do: return a value (or nothing), or throw an exception of some type. */
    static final class Expect {
        final Object value;
        final boolean returnsNothing;
        final Class<? extends Throwable> exception;

        private Expect(Object value, boolean returnsNothing, Class<? extends Throwable> exception) {
            this.value = value;
            this.returnsNothing = returnsNothing;
            this.exception = exception;
        }

        static Expect nothing() {
            return new Expect(null, true, null);
        }

        static Expect value(Object value) {
            return new Expect(value, false, null);
        }

        static Expect exception(Class<? extends Throwable> type) {
            return new Expect(null, false, type);
        }
    }

    /** How a check started and the calls made since, so that a failure can say exactly what happened. */
    static final class Story {
        final String start;
        final List<String> steps = new ArrayList<>();

        Story(String start) {
            this.start = start;
        }

        void step(String s) {
            steps.add(s);
        }

        Fail fail(String problem) {
            String context = start;
            if (!steps.isEmpty()) context = (start.isEmpty() ? "" : start + "; then ") + compactSteps(steps);
            return new Fail(context.isEmpty() ? problem : context + ": " + problem);
        }

        void check(String label, Outcome o, Expect e) {
            if (o.thrown instanceof LinkageError && Lab.currentMode == Mode.GRADER_CLASSES) {
                // The student's StackApps needs something the grader's LinkedStack or CircularQueue lacks.
                throw new Fail(fail(label + " threw " + describe(o.thrown)).getMessage(), true);
            }
            if (e.exception != null) {
                if (o.thrown == null) {
                    throw fail(label + " should throw " + e.exception.getSimpleName() + ", but it "
                            + (o.returnsNothing ? "returned normally" : "returned " + show(o.value)));
                }
                if (!e.exception.isInstance(o.thrown)) {
                    throw fail(label + " should throw " + e.exception.getSimpleName() + ", but it threw " + describe(o.thrown));
                }
                return;
            }
            if (o.thrown != null) throw fail(label + " threw " + describe(o.thrown));
            if (!e.returnsNothing && !sameValue(e.value, o.value)) {
                throw fail(label + " returned " + show(o.value) + ", but it should return " + show(e.value));
            }
        }
    }

    static String compactSteps(List<String> steps) {
        if (steps.size() <= 10) return String.join(", ", steps);
        return String.join(", ", steps.subList(0, 4)) + ", ... (" + steps.size() + " calls in all) ..., "
                + String.join(", ", steps.subList(steps.size() - 3, steps.size()));
    }

    static boolean sameValue(Object expected, Object actual) {
        if (expected instanceof Number && actual instanceof Number) {
            boolean whole = actual instanceof Integer || actual instanceof Long || actual instanceof Short || actual instanceof Byte;
            return whole && ((Number) expected).longValue() == ((Number) actual).longValue();
        }
        if (expected instanceof String && actual instanceof CharSequence) return expected.equals(actual.toString());
        return Objects.equals(expected, actual);
    }

    /** A value as it would be written in Java (without calling the student's toString()). */
    static String show(Object value) {
        if (value == null) return "null";
        if (value instanceof String) return "\"" + shorten(escape((String) value), 80) + "\"";
        if (value instanceof Number || value instanceof Boolean) return String.valueOf(value);
        if (value instanceof Character) return "'" + escape(value.toString()) + "'";
        return "a " + value.getClass().getSimpleName() + " object";
    }

    /** One line about an exception thrown by the student's code: its type, where it came from, and its message. */
    static String describe(Throwable t) {
        if (t instanceof ExceptionInInitializerError && t.getCause() != null) t = t.getCause();
        String type = t.getClass().getSimpleName().isEmpty() ? t.getClass().getName() : t.getClass().getSimpleName();
        StringBuilder s = new StringBuilder(type);
        StackTraceElement[] frames;
        try {
            frames = t.getStackTrace();
        } catch (Throwable e) {
            frames = new StackTraceElement[0];
        }
        for (StackTraceElement frame : frames) {
            String c = frame.getClassName();
            String file = frame.getFileName();
            if (STUDENT_CLASS_NAMES.contains(c) && file != null && !file.startsWith("Grader") && frame.getLineNumber() > 0) {
                String method = frame.getMethodName();
                if (method.equals("<init>")) method = "constructor";
                else if (method.equals("<clinit>")) method = "static initializer";
                else if (method.startsWith("lambda$")) method = method.split("\\$")[1];
                s.append(" at ").append(file).append(" line ").append(frame.getLineNumber()).append(" (in ").append(method).append(")");
                break;
            }
        }
        if (t instanceof StackOverflowError) {
            s.append(" (infinite recursion?)");
        } else {
            String message;
            try {
                message = t.getMessage();
            } catch (Throwable e) {
                message = null;
            }
            if (message != null && !message.isBlank()) s.append(": ").append(shorten(oneLine(message), 150));
        }
        return s.toString();
    }

    // ======================================================================
    //  The report and the marks
    // ======================================================================

    static final class Result {
        final String id;
        String inputs = "", graded;
        final int[] marks = new int[GRADED.length];
        String fatal;                                              // why nothing could be graded
        final List<String> compileErrors = new ArrayList<>();
        final List<String> reportNotes = new ArrayList<>();        // shown at the top of the report
        final Set<String> csvNotes = new LinkedHashSet<>();        // short notes for grades.csv
        List<List<RuleBreak>> ruleBreaks;
        RunResult run;
        final boolean[] allPassed = new boolean[GRADED.length];   // every check of the method passed
        final Set<Integer> publicOnly = new TreeSet<>();           // methods with a check passed only through public methods

        Result(String id) {
            this.id = id;
        }

        void fill(RunResult run) {
            this.run = run;
            reportNotes.addAll(run.notes);
            for (String note : run.notes) csvNotes.add(note.replaceAll(";.*", ""));
            Arrays.fill(allPassed, true);
            for (Check c : CHECKS) {
                CheckResult cr = run.checks[c.id];
                if (cr == null || !cr.passed()) {
                    allPassed[c.graded] = false;
                } else if (c.modes[cr.passedMode()] == Mode.PUBLIC) {
                    publicOnly.add(c.graded);
                }
            }
            List<String> broken = new ArrayList<>();   // methods that lost their mark only because of a rule
            for (int g = 0; g < GRADED.length; g++) {
                boolean rulesOk = ruleBreaks.get(g).isEmpty();
                if (!rulesOk && allPassed[g]) broken.add(GRADED[g].column);
                marks[g] = allPassed[g] && (rulesOk || !ENFORCE_RULES) ? 1 : 0;
            }
            if (!broken.isEmpty()) csvNotes.add((ENFORCE_RULES ? "0 for breaking a rule: " : "breaks a rule: ") + String.join(", ", broken));
            Set<Integer> timedOut = new TreeSet<>(run.timedOut), stopped = new TreeSet<>(run.stopped);
            timedOut.removeIf(g -> allPassed[g]);   // only where it cost the mark
            stopped.removeIf(g -> allPassed[g]);
            if (!timedOut.isEmpty()) csvNotes.add("infinite loop? " + columns(timedOut));
            if (!stopped.isEmpty()) csvNotes.add("System.exit? " + columns(stopped));
            if (!publicOnly.isEmpty()) csvNotes.add("fields not used as the README says (passed through public methods): " + columns(publicOnly));
        }

        int partTotal(int part) {
            int sum = 0;
            for (int g = 0; g < GRADED.length; g++) if (GRADED[g].part == part) sum += marks[g];
            return sum;
        }

        int total() {
            int sum = 0;
            for (int m : marks) sum += m;
            return sum;
        }
    }

    static boolean noCheckPassed(Result r, int g) {
        for (Check c : CHECKS) {
            if (c.graded == g && r.run.checks[c.id] != null && r.run.checks[c.id].passed()) return false;
        }
        return true;
    }

    static String columns(Collection<Integer> graded) {
        return graded.stream().map(g -> GRADED[g].column).collect(Collectors.joining(", "));
    }

    static List<String> report(Result r) {
        List<String> out = new ArrayList<>();
        out.add("CMPT 225 Lab 4 (stacks and queues): autograder report");
        out.add("Submission: " + r.id + (r.inputs.isEmpty() || r.inputs.equals(r.id) ? "" : "  (" + r.inputs + ")"));
        if (r.graded != null) out.add("Graded:     " + r.graded);
        for (String note : r.reportNotes) out.add("Note: " + note);
        out.add("");
        if (r.fatal != null) {
            out.add(r.fatal);
        } else if (!r.compileErrors.isEmpty()) {
            out.add("The code does not compile, so every method scores 0. The compiler says:");
            for (String e : r.compileErrors) out.add("    " + e);
        } else {
            out.add("Each method earns its mark only if it passes all of its checks and follows the lab rules.");
            for (int part = 1; part <= 3; part++) {
                int max = 0;
                for (Graded g : GRADED) if (g.part == part) max++;
                out.add("");
                out.add(String.format("%-64s %2d / %d", PART_TITLES[part], r.partTotal(part), max));
                for (int g = 0; g < GRADED.length; g++) {
                    if (GRADED[g].part != part) continue;
                    out.add(String.format("  %-62s %2d / 1", GRADED[g].label, r.marks[g]));
                    for (Check c : CHECKS) {
                        if (c.graded != g) continue;
                        CheckResult cr = r.run.checks[c.id];
                        boolean passed = cr != null && cr.passed();
                        out.add("      " + (passed ? "PASS  " : "FAIL  ") + c.what);
                        if (!passed && cr != null) out.add("            " + cr.explain());
                    }
                    for (RuleBreak b : r.ruleBreaks.get(g)) {
                        // An unfinished method trivially "never uses a LinkedStack": say so only if something works.
                        if (!r.allPassed[g] && b.rule == Rule.USES_STACK && noCheckPassed(r, g)) continue;
                        out.add("      RULE  " + b.text + (!ENFORCE_RULES ? " (not enforced)" : r.allPassed[g] ? ", so this method scores 0" : ""));
                    }
                    if (r.publicOnly.contains(g)) {
                        out.add("      Note: some checks passed only through public methods; the fields ("
                                + (GRADED[g].part == 1 ? "top and size" : "data, front and count") + ") are not used as the README describes.");
                    }
                }
            }
        }
        out.add("");
        out.add("Total: " + r.total() + " / " + GRADED.length);
        return out;
    }

    // ======================================================================
    //  Small helpers
    // ======================================================================

    /** Reads a source file: UTF-8 (bad bytes become U+FFFD instead of compile errors), without a byte-order mark. */
    static String readSource(Path file) throws IOException {
        byte[] bytes = Files.readAllBytes(file);
        String s = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPLACE)
                .onUnmappableCharacter(CodingErrorAction.REPLACE).decode(ByteBuffer.wrap(bytes)).toString();
        return s.length() > 0 && s.charAt(0) == '\uFEFF' ? s.substring(1) : s;
    }

    static final Pattern COMMENTS = Pattern.compile("/\\*.*?\\*/|//[^\\n]*", Pattern.DOTALL);

    static String stripComments(String source) {
        return COMMENTS.matcher(source).replaceAll(" ");
    }

    static List<String> readLines(Path file) {
        try {
            return Arrays.asList(new String(Files.readAllBytes(file), StandardCharsets.UTF_8).split("\\R"));
        } catch (IOException e) {
            return List.of();
        }
    }

    static void deleteQuietly(Path dir) {
        if (dir == null) return;
        try (Stream<Path> paths = Files.walk(dir)) {
            for (Path p : paths.sorted(Comparator.reverseOrder()).collect(Collectors.toList())) Files.deleteIfExists(p);
        } catch (IOException | RuntimeException e) {
            // a leftover temporary folder does no harm
        }
    }

    static void deleteContents(Path dir) throws IOException {
        try (Stream<Path> paths = Files.walk(dir)) {
            for (Path p : paths.sorted(Comparator.reverseOrder()).collect(Collectors.toList())) if (!p.equals(dir)) Files.deleteIfExists(p);
        }
    }

    static String showValues(int[] values) {
        List<Integer> list = new ArrayList<>();
        for (int v : values) list.add(v);
        return showValues(list);
    }

    static String showValues(List<Integer> values) {
        if (values.size() <= 12) return values.toString();
        return "[" + values.subList(0, 5).stream().map(String::valueOf).collect(Collectors.joining(", ")) + ", ..., "
                + values.subList(values.size() - 2, values.size()).stream().map(String::valueOf).collect(Collectors.joining(", "))
                + "] (" + values.size() + " values)";
    }

    /** "top -> 30 -> 20 -> null", shortened if long. */
    static String showNodes(List<Integer> values, boolean more) {
        StringBuilder s = new StringBuilder("top");
        int n = values.size();
        for (int i = 0; i < n; i++) {
            if (n > 12 && i == 5) {
                s.append(" -> ...");
                i = more ? n : n - 3;
                if (i >= n) break;
            }
            s.append(" -> ").append(values.get(i));
        }
        s.append(more ? " -> ... (more nodes than expected, or a cycle)" : " -> null" + (n > 12 ? " (" + n + " nodes)" : ""));
        return s.toString();
    }

    /** "data = [5, 6, _, 4], front = 3, count = 2", where _ is a slot nobody wrote to. */
    static String showArray(int[] array, int front, int count) {
        String slots = array.length > 20 ? "(" + array.length + " slots)"
                : Arrays.stream(array).mapToObj(v -> v == QueueUnderTest.EMPTY_SLOT ? "_" : String.valueOf(v)).collect(Collectors.joining(", ", "[", "]"));
        return "data = " + slots + ", front = " + front + ", count = " + count;
    }

    static String typeList(Class<?>[] types) {
        return Arrays.stream(types).map(Class::getSimpleName).collect(Collectors.joining(", "));
    }

    static String escape(String s) {
        StringBuilder b = new StringBuilder();
        for (char ch : s.toCharArray()) {
            switch (ch) {
                case '"': b.append("\\\""); break;
                case '\\': b.append("\\\\"); break;
                case '\n': b.append("\\n"); break;
                case '\r': b.append("\\r"); break;
                case '\t': b.append("\\t"); break;
                default:
                    if (ch < 32) b.append(String.format("\\u%04x", (int) ch));
                    else b.append(ch);
            }
        }
        return b.toString();
    }

    static String oneLine(String s) {
        return s == null ? "" : s.replaceAll("\\s*\\R\\s*", "; ").trim();
    }

    static String shorten(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max) + "... (" + s.length() + " characters)";
    }

    static String seconds(long ms) {
        return (ms % 1000 == 0 ? String.valueOf(ms / 1000) : String.valueOf(ms / 1000.0)) + " seconds";
    }

    static String slashes(Path p) {
        return p.toString().replace('\\', '/');
    }

    static String stripExtension(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        for (String ext : List.of(".zip", ".java")) {
            if (lower.endsWith(ext)) return name.substring(0, name.length() - ext.length());
        }
        return name;
    }

    static String safeFileName(String id) {
        return id.replace("/", "__").replaceAll("[^A-Za-z0-9._-]", "_");
    }

    static String csvField(String s) {
        if (s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r")) return "\"" + s.replace("\"", "\"\"") + "\"";
        return s;
    }

    static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows");
    }

    // ======================================================================
    //  Building blocks
    // ======================================================================

    /** One of the 14 methods in the rubric. */
    static final class Graded {
        final int part;
        final String cls, declaration;
        final String name;         // "push", or "<init>" for the constructor
        final String label;        // "push(int x)"
        final String key;          // "push(int)": the name and parameter types, as the rule checker writes them
        final String returnType;   // "void", "int", ... ("" for the constructor)
        final String column;       // "LinkedStack.push", for grades.csv

        Graded(int part, String cls, String declaration) {
            this.part = part;
            this.cls = cls;
            this.declaration = declaration;
            int paren = declaration.indexOf('(');
            String[] words = declaration.substring(0, paren).trim().split("\\s+");
            String last = words[words.length - 1];
            this.name = last.equals(cls) ? "<init>" : last;
            this.returnType = last.equals(cls) ? "" : words[words.length - 2];
            this.label = declaration.substring(declaration.lastIndexOf(' ', paren) + 1);
            String params = declaration.substring(paren + 1, declaration.indexOf(')')).trim();
            this.key = name + "(" + (params.isEmpty() ? "" : Arrays.stream(params.split(","))
                    .map(p -> p.trim().split("\\s+")[0]).collect(Collectors.joining(","))) + ")";
            this.column = cls + "." + (name.equals("<init>") ? "constructor" : name);
        }

        boolean isStatic() {
            return declaration.contains(" static ");
        }
    }

    /** The ways an attempt at a check can use the student's code. */
    enum Mode {
        FIELDS,           // set up and checked through the fields; only the method being tested is called
        PUBLIC,           // public methods only
        GRADER_CLASSES,   // Part 3, with the grader's LinkedStack and CircularQueue
        OWN_CLASSES,      // Part 3, with the student's LinkedStack and CircularQueue
        DIRECT            // the only way (the constructor's exceptions)
    }

    interface Body {
        void run(Lab lab) throws Exception;
    }

    /** One check: it passes if any of its attempts (one per mode, tried in order) passes. */
    static final class Check {
        final int id, graded;
        final String what;
        final Mode[] modes;
        final Body body;

        Check(int id, int graded, String what, Mode[] modes, Body body) {
            this.id = id;
            this.graded = graded;
            this.what = what;
            this.modes = modes;
            this.body = body;
        }
    }

    /** One call in a check, such as push(7) or pop(). */
    static final class Op {
        final String name;
        final int arg;
        final boolean hasArg;

        Op(String name) {
            this.name = name;
            this.arg = 0;
            this.hasArg = false;
        }

        Op(String name, int arg) {
            this.name = name;
            this.arg = arg;
            this.hasArg = true;
        }

        String label() {
            return name + "(" + (hasArg ? String.valueOf(arg) : "") + ")";
        }
    }

    /** How a queue check starts: the capacity, the index of the front element, and the values, front first. */
    static final class QueueStart {
        final int capacity, front;
        final int[] values;

        QueueStart(int capacity, int front, int[] values) {
            if (values.length > capacity || front < 0 || front >= capacity) throw new IllegalArgumentException("bad queue");
            this.capacity = capacity;
            this.front = front;
            this.values = values;
        }

        Deque<Integer> model() {
            Deque<Integer> model = new ArrayDeque<>();
            for (int v : values) model.addLast(v);
            return model;
        }
    }

    /** What the test JVM printed for the grader. */
    static final class JvmRun {
        final List<String> lines = new ArrayList<>();
        boolean finished;    // false if it was stopped for taking too long
        String errors = "";  // what it printed on stderr
    }

    static final class Attempt {
        final int mode;
        final boolean passed, setup;   // setup: the attempt could not use the code the way it needed
        final String message;

        Attempt(int mode, boolean passed, String message, boolean setup) {
            this.mode = mode;
            this.passed = passed;
            this.message = message;
            this.setup = setup;
        }
    }

    static final class CheckResult {
        final List<Attempt> attempts = new ArrayList<>();

        boolean passed() {
            return attempts.stream().anyMatch(a -> a.passed);
        }

        int passedMode() {
            return attempts.stream().filter(a -> a.passed).findFirst().map(a -> a.mode).orElse(-1);
        }

        /**
         * What went wrong: the first attempt's message (which calls only the method being tested),
         * unless that attempt could not use the code the way it needed and a later one could.
         */
        String explain() {
            for (Attempt a : attempts) if (!a.setup) return a.message;
            return attempts.isEmpty() ? "" : attempts.get(0).message;
        }
    }

    /** The results of all the checks for one submission. */
    static final class RunResult {
        final CheckResult[] checks = new CheckResult[CHECKS.size()];
        final Set<String> notes = new LinkedHashSet<>();
        final Set<Integer> timedOut = new TreeSet<>(), stopped = new TreeSet<>();   // graded methods

        void attempt(int check, int mode, boolean passed, String message, boolean setup) {
            if (checks[check] == null) checks[check] = new CheckResult();
            checks[check].attempts.add(new Attempt(mode, passed, message, setup));
        }
    }

    // ======================================================================
    //  The grader's own classes, used for Part 3 (so that a bug in a student's
    //  LinkedStack or CircularQueue does not cost marks in Part 3), and the
    //  starter code, used when a file is missing. The grader's classes are not
    //  public and their files are named Grader*.java, so that exceptions thrown
    //  in them are never reported as being on a line of the student's code.
    // ======================================================================

    static final String GRADER_NODE = """
            class Node {
                int data;
                Node next;

                Node(int data) { this(data, null); }
                Node(int data, Node next) { this.data = data; this.next = next; }
            }
            """;

    static final String GRADER_LINKED_STACK = """
            class LinkedStack {
                private Node top;
                private int size;

                public LinkedStack() { }

                public void push(int x) {
                    top = new Node(x, top);
                    size++;
                }

                public int pop() {
                    if (top == null) throw new java.util.NoSuchElementException("pop() on an empty stack");
                    int value = top.data;
                    top = top.next;
                    size--;
                    return value;
                }

                public int peek() {
                    if (top == null) throw new java.util.NoSuchElementException("peek() on an empty stack");
                    return top.data;
                }

                public boolean isEmpty() { return size == 0; }

                public int size() { return size; }
            }
            """;

    static final String GRADER_CIRCULAR_QUEUE = """
            class CircularQueue {
                private int[] data;
                private int front;
                private int count;

                public CircularQueue(int capacity) {
                    if (capacity < 1) throw new IllegalArgumentException("capacity < 1: " + capacity);
                    data = new int[capacity];
                }

                public void enqueue(int x) {
                    if (count == data.length) throw new IllegalStateException("enqueue() on a full queue");
                    data[(front + count) % data.length] = x;
                    count++;
                }

                public int dequeue() {
                    if (count == 0) throw new java.util.NoSuchElementException("dequeue() on an empty queue");
                    int value = data[front];
                    front = (front + 1) % data.length;
                    count--;
                    return value;
                }

                public int peek() {
                    if (count == 0) throw new java.util.NoSuchElementException("peek() on an empty queue");
                    return data[front];
                }

                public boolean isEmpty() { return count == 0; }

                public boolean isFull() { return count == data.length; }

                public int size() { return count; }
            }
            """;

    static final String STARTER_NODE = """
            class Node {
                int  data;
                Node next;

                Node(int data)            { this(data, null); }
                Node(int data, Node next) { this.data = data; this.next = next; }
            }
            """;

    static final String STARTER_LINKED_STACK = """
            public class LinkedStack {
                private Node top;
                private int size;

                public LinkedStack() { top = null; size = 0; }
                public void push(int x) { throw new UnsupportedOperationException("push is not implemented yet"); }
                public int pop() { throw new UnsupportedOperationException("pop is not implemented yet"); }
                public int peek() { throw new UnsupportedOperationException("peek is not implemented yet"); }
                public boolean isEmpty() { throw new UnsupportedOperationException("isEmpty is not implemented yet"); }
                public int size() { throw new UnsupportedOperationException("size is not implemented yet"); }
            }
            """;

    static final String STARTER_CIRCULAR_QUEUE = """
            public class CircularQueue {
                private int[] data;
                private int front;
                private int count;

                public CircularQueue(int capacity) { }
                public void enqueue(int x) { throw new UnsupportedOperationException("enqueue is not implemented yet"); }
                public int dequeue() { throw new UnsupportedOperationException("dequeue is not implemented yet"); }
                public int peek() { throw new UnsupportedOperationException("peek is not implemented yet"); }
                public boolean isEmpty() { throw new UnsupportedOperationException("isEmpty is not implemented yet"); }
                public boolean isFull() { throw new UnsupportedOperationException("isFull is not implemented yet"); }
                public int size() { throw new UnsupportedOperationException("size is not implemented yet"); }
            }
            """;

    static final String STARTER_STACK_APPS = """
            public class StackApps {
                public static String toBinary(int n) { throw new UnsupportedOperationException("toBinary is not implemented yet"); }
                public static void reverse(CircularQueue q) { throw new UnsupportedOperationException("reverse is not implemented yet"); }
            }
            """;
}
