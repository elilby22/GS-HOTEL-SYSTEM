package com.grandstay.service;

import com.grandstay.db.Dao;

import java.sql.SQLException;

/**
 * The cleaning task and the room it belongs to move together, so the housekeeping screen,
 * the dashboard counters and the reports never disagree about a room.
 */
public final class HousekeepingService {
    private HousekeepingService() { }

    public static final String PENDING = "Pending", WORKING = "In Progress", DONE = "Done";

    /** Done -> the room is available again; anything else -> the room still needs cleaning. */
    public static String roomStatusFor(String taskStatus) {
        return DONE.equals(taskStatus) ? "Available" : "Cleaning";
    }

    /** Sets the task status and the matching room status in one go. */
    public static void setStatus(int taskId, String taskStatus) throws SQLException {
        Dao.update("UPDATE housekeeping_tasks SET status = ? WHERE task_id = ?", taskStatus, taskId);
        Dao.update("UPDATE rooms SET status = ? WHERE room_id ="
                 + " (SELECT room_id FROM housekeeping_tasks WHERE task_id = ?)",
                roomStatusFor(taskStatus), taskId);
    }
}
