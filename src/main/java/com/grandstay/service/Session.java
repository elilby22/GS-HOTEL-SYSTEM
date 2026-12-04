package com.grandstay.service;

import com.grandstay.model.Employee;

/** Holds the logged-in employee. */
public final class Session {
    private static Employee current;
    private Session() { }
    public static Employee get()          { return current; }
    public static void set(Employee e)    { current = e; }
    public static void clear()            { current = null; }
}
