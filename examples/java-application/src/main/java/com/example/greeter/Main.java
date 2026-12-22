package com.example.greeter;

/**
 * Prints a greeting.
 */
public final class Main {
    private Main() {
    }

    /**
     * Greets everyone named in the arguments.
     *
     * @param args the names to greet
     */
    public static void main(String[] args) {
        System.out.println(Greeter.greet(args));
    }
}
