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
