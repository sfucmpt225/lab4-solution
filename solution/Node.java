/**
 * A node of a singly linked list of ints: the same Node class used in lectures.
 *
 * GIVEN: do not change this file, and do not submit it.
 */
class Node {
    int  data;
    Node next;

    Node(int data)            { this(data, null); }
    Node(int data, Node next) { this.data = data; this.next = next; }
}
