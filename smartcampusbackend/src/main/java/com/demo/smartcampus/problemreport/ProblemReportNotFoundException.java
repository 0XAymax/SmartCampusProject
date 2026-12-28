package com.demo.smartcampus.problemreport;

public class ProblemReportNotFoundException extends RuntimeException {
    public ProblemReportNotFoundException() { super("Problem report not found"); }
}
