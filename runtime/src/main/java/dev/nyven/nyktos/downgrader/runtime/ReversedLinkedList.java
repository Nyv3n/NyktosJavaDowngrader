package dev.nyven.nyktos.downgrader.runtime;

import java.io.InvalidObjectException;
import java.io.ObjectOutputStream;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;
import java.util.Spliterator;

/**
 * A view of a linked list in reverse order. Changes go to the original. It has to be a {@link LinkedList}
 * itself, but holds no elements of its own.
 */
final class ReversedLinkedList<E> extends LinkedList<E> implements ReversedCollection {

    private static final long serialVersionUID = 1L;

    private final LinkedList<E> original;
    private final transient ReversedList<E> list;
    private final transient ReversedDeque<E> deque;

    ReversedLinkedList(LinkedList<E> original) {
        this.original = original;
        list = new ReversedList<>(original);
        deque = new ReversedDeque<>(original);
    }

    LinkedList<E> original() {
        return original;
    }

    @Override
    public int size() {
        return original.size();
    }

    @Override
    public E getFirst() {
        return deque.getFirst();
    }

    @Override
    public E getLast() {
        return deque.getLast();
    }

    @Override
    public E removeFirst() {
        return deque.removeFirst();
    }

    @Override
    public E removeLast() {
        return deque.removeLast();
    }

    @Override
    public E peek() {
        return deque.peek();
    }

    @Override
    public E peekFirst() {
        return deque.peekFirst();
    }

    @Override
    public E peekLast() {
        return deque.peekLast();
    }

    @Override
    public E element() {
        return deque.element();
    }

    @Override
    public E poll() {
        return deque.poll();
    }

    @Override
    public E pollFirst() {
        return deque.pollFirst();
    }

    @Override
    public E pollLast() {
        return deque.pollLast();
    }

    @Override
    public E pop() {
        return deque.pop();
    }

    @Override
    public E remove() {
        return deque.remove();
    }

    @Override
    public void addFirst(E element) {
        deque.addFirst(element);
    }

    @Override
    public void addLast(E element) {
        deque.addLast(element);
    }

    @Override
    public void push(E element) {
        deque.push(element);
    }

    @Override
    public boolean add(E element) {
        return deque.add(element);
    }

    @Override
    public boolean offer(E element) {
        return deque.offer(element);
    }

    @Override
    public boolean offerFirst(E element) {
        return deque.offerFirst(element);
    }

    @Override
    public boolean offerLast(E element) {
        return deque.offerLast(element);
    }

    @Override
    public boolean contains(Object element) {
        return deque.contains(element);
    }

    @Override
    public boolean remove(Object element) {
        return deque.remove(element);
    }

    @Override
    public boolean removeFirstOccurrence(Object element) {
        return deque.removeFirstOccurrence(element);
    }

    @Override
    public boolean removeLastOccurrence(Object element) {
        return deque.removeLastOccurrence(element);
    }

    @Override
    public Iterator<E> descendingIterator() {
        return deque.descendingIterator();
    }

    @Override
    public void clear() {
        original.clear();
    }

    @Override
    public E get(int index) {
        return list.get(index);
    }

    @Override
    public E set(int index, E element) {
        return list.set(index, element);
    }

    @Override
    public void add(int index, E element) {
        list.add(index, element);
    }

    @Override
    public E remove(int index) {
        return list.remove(index);
    }

    @Override
    public boolean addAll(Collection<? extends E> elements) {
        return list.addAll(elements);
    }

    @Override
    public boolean addAll(int index, Collection<? extends E> elements) {
        return list.addAll(index, elements);
    }

    @Override
    public int indexOf(Object element) {
        return list.indexOf(element);
    }

    @Override
    public int lastIndexOf(Object element) {
        return list.lastIndexOf(element);
    }

    @Override
    public ListIterator<E> listIterator(int index) {
        return list.listIterator(index);
    }

    @Override
    public List<E> subList(int from, int to) {
        return list.subList(from, to);
    }

    @Override
    public Object[] toArray() {
        return list.toArray();
    }

    @Override
    public <T> T[] toArray(T[] array) {
        return list.toArray(array);
    }

    @Override
    public Spliterator<E> spliterator() {
        return list.spliterator();
    }

    private void writeObject(ObjectOutputStream stream) throws InvalidObjectException {
        throw new InvalidObjectException("not serializable");
    }
}
