package com.mycompany.javafxapplication1.remote;

public class CommandResult {

    private final int exitCode;
    private final String stdout;
    private final String stderr;

    public CommandResult(int exitCode, String stdout, String stderr) {
        this.exitCode = exitCode;
        this.stdout = stdout;
        this.stderr = stderr;
    }

    public int getExitCode() {
        return exitCode;
    }

    public String getStdout() {
        return stdout;
    }

    public String getStderr() {
        return stderr;
    }

    @Override
    public String toString() {
        return "ExitCode=" + exitCode +
               "\nSTDOUT:\n" + stdout +
               "\nSTDERR:\n" + stderr;
    }
}
