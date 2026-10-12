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
