package com.a2zdsatracker.model;

public enum Topic {
    BASICS("Basics", "Learn the Basics"),
    SORTING("Sorting Techniques", "Sorting Techniques"),
    ARRAYS("Arrays", "Arrays"),
    BINARY_SEARCH("Binary Search", "Binary Search"),
    STRINGS("Strings", "Strings"),
    LINKED_LIST("Linked List", "Linked List"),
    RECURSION("Recursion", "Recursion"),
    BIT_MANIPULATION("Bit Manipulation", "Bit Manipulation"),
    STACK_QUEUE("Stack & Queue", "Stack & Queues"),
    SLIDING_WINDOW("Two Pointers", "Sliding Window & Two Pointer"),
    HEAPS("Heaps", "Heaps"),
    GREEDY("Greedy Algorithms", "Greedy Algorithms"),
    BINARY_TREES("Binary Tree", "Binary Trees"),
    BST("Binary Search Tree", "Binary Search Trees"),
    GRAPHS("Graphs", "Graphs"),
    DP("Dynamic Programming", "Dynamic Programming"),
    TRIES("Tries", "Tries");

    private final String jsonKey;
    private final String displayName;

    Topic(String jsonKey, String displayName) {
        this.jsonKey = jsonKey;
        this.displayName = displayName;
    }

    public String getJsonKey() { return jsonKey; }
    public String getDisplayName() { return displayName; }

    public boolean matches(String topicName) {
        return topicName != null && (jsonKey.equalsIgnoreCase(topicName) || displayName.equalsIgnoreCase(topicName));
    }
}
