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
