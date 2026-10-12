# Assignment: Stacks and Queues — Reference Solution

> **Confidential: for instructors and markers only.** Do not distribute to students before the deadline.

The same code is in the `solution/` folder, ready to compile with the given `Node.java`. It passes all 26 automated tests (38 / 38) and all 14 sample checks, and compiles with Java 8 or later.

## Summary

| Method | Idea | Time |
|:--|:--|:--:|
| `LinkedStack.push` | New node in front of `top`: `top = new Node(x, top)` | O(1) |
| `LinkedStack.pop` / `peek` | Check for empty, then use (and for `pop`, unlink) the first node | O(1) |
| `LinkedStack.isEmpty` / `size` | `top == null` / the `size` field | O(1) |
| `CircularQueue.enqueue` | Check for full, then write at `(front + count) % data.length` | O(1) |
| `CircularQueue.dequeue` | Check for empty, read `data[front]`, then `front = (front + 1) % data.length` | O(1) |
| `CircularQueue.peek` / `isEmpty` / `isFull` / `size` | `data[front]` / `count == 0` / `count == data.length` / `count` | O(1) |
| `StackApps.toBinary` | Push `n % 2` while halving `n`, then pop the bits into a `StringBuilder` (special case: 0) | O(log n) |
| `StackApps.reverse` | Dequeue everything onto a stack, then pop everything back into the queue | O(n) |

## Part 1: `LinkedStack.java`

```java
/*
 * Name:           Reference solution
 * Student number: -
 */

import java.util.NoSuchElementException;

/**
 * Part 1: a stack of ints stored in a singly linked list.
 *
 * The top of the stack is the first node of the list. After push(10),
 * push(20) and push(30), the list looks like this:
 *
 *     top -> [30] -> [20] -> [10] -> null        size = 3
 *
 * Every operation works at the front of the list, so each one runs in O(1) time.
 */
public class LinkedStack {

    private Node top;   // first node of the list = top of the stack (null when empty)
    private int size;   // number of elements in the stack

    /** Creates an empty stack. */
    public LinkedStack() {
        top = null;
        size = 0;
    }

    /** Adds x to the top of the stack. */
    public void push(int x) {
        top = new Node(x, top);   // the new node points to the old top
        size++;
    }

    /**
     * Removes and returns the value on top of the stack.
     *
     * @throws NoSuchElementException if the stack is empty
     */
    public int pop() {
        if (isEmpty()) {
            throw new NoSuchElementException("pop() on an empty stack");
        }
        int value = top.data;
        top = top.next;           // unlink the old top; the garbage collector reclaims it
        size--;
        return value;
    }

    /**
     * Returns the value on top of the stack without removing it.
     *
     * @throws NoSuchElementException if the stack is empty
     */
    public int peek() {
        if (isEmpty()) {
            throw new NoSuchElementException("peek() on an empty stack");
        }
        return top.data;
    }

    /** Returns true if the stack has no elements. */
    public boolean isEmpty() {
        return top == null;
    }

    /** Returns the number of elements in the stack. */
    public int size() {
        return size;
    }
}
```

## Part 2: `CircularQueue.java`

```java
/*
 * Name:           Reference solution
 * Student number: -
 */

import java.util.NoSuchElementException;

/**
 * Part 2: a queue of ints stored in a circular array with a fixed capacity.
 *
 * The queue's elements sit in count consecutive slots starting at index
 * front, wrapping around from the last index of the array back to index 0.
 * For example, with capacity 4, front = 3 and count = 3:
 *
 *     index:    0     1     2     3
 *     data:  [  5 ][  6 ][    ][  4 ]      queue, front to back: 4 5 6
 *
 * Indices wrap around with % data.length, so no element is ever shifted
 * and every operation runs in O(1) time.
 */
public class CircularQueue {

    private int[] data;   // the circular array; data.length is the capacity
    private int front;    // index of the front element
    private int count;    // number of elements in the queue

    /**
     * Creates an empty queue that can hold up to capacity elements.
     *
     * @throws IllegalArgumentException if capacity < 1
     */
    public CircularQueue(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity must be at least 1, but was " + capacity);
        }
        data = new int[capacity];
        front = 0;
        count = 0;
    }

    /**
     * Adds x at the back of the queue.
     *
     * @throws IllegalStateException if the queue is full (the queue is left unchanged)
     */
    public void enqueue(int x) {
        if (isFull()) {
            throw new IllegalStateException("enqueue() on a full queue");
        }
        int back = (front + count) % data.length;   // first free slot, wrapping to 0 if needed
        data[back] = x;
        count++;
    }

    /**
     * Removes and returns the value at the front of the queue.
     *
     * @throws NoSuchElementException if the queue is empty
     */
    public int dequeue() {
        if (isEmpty()) {
            throw new NoSuchElementException("dequeue() on an empty queue");
        }
        int value = data[front];
        front = (front + 1) % data.length;          // move the front forward, wrapping to 0 if needed
        count--;
        return value;
    }

    /**
     * Returns the value at the front of the queue without removing it.
     *
     * @throws NoSuchElementException if the queue is empty
     */
    public int peek() {
        if (isEmpty()) {
            throw new NoSuchElementException("peek() on an empty queue");
        }
        return data[front];
    }

    /** Returns true if the queue has no elements. */
    public boolean isEmpty() {
        return count == 0;
    }

    /** Returns true if the queue holds as many elements as its capacity. */
    public boolean isFull() {
        return count == data.length;
    }

    /** Returns the number of elements in the queue. */
    public int size() {
        return count;
    }
}
```

## Part 3: `StackApps.java`

```java
/*
 * Name:           Reference solution
 * Student number: -
 */

/**
 * Part 3: two small problems solved with a LinkedStack.
 */
public class StackApps {

    /**
     * Returns n written in binary (base 2), with no leading zeros.
     * For example, toBinary(0) is "0", toBinary(6) is "110" and
     * toBinary(13) is "1101". Runs in O(log n) time.
     *
     * @throws IllegalArgumentException if n < 0
     */
    public static String toBinary(int n) {
        if (n < 0) {
            throw new IllegalArgumentException("n must not be negative, but was " + n);
        }
        if (n == 0) {
            return "0";                 // the loop below would push no bits at all
        }

        // Dividing by 2 produces the bits last bit first...
        LinkedStack bits = new LinkedStack();
        while (n > 0) {
            bits.push(n % 2);
            n = n / 2;
        }

        // ...so popping them gives the first bit first.
        StringBuilder result = new StringBuilder();
        while (!bits.isEmpty()) {
            result.append(bits.pop());
        }
        return result.toString();
    }

    /**
     * Reverses the order of the elements in q. For example, if q holds
     * 1 2 3 4 (front to back), then afterwards it holds 4 3 2 1.
     * Uses a LinkedStack as the only extra storage. Runs in O(n) time.
     */
    public static void reverse(CircularQueue q) {
        LinkedStack stack = new LinkedStack();
        while (!q.isEmpty()) {
            stack.push(q.dequeue());    // the old front goes in first, so it ends up at the bottom
        }
        while (!stack.isEmpty()) {
            q.enqueue(stack.pop());     // the old back comes out first, so it becomes the new front
        }
    }
}
```
