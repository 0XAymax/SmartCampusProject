package com.demo.smartcampus.classroom.outage;

public class RoomOutageNotFoundException extends RuntimeException {
    public RoomOutageNotFoundException() { super("Room outage not found"); }
}
