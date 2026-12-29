package com.mycompany.javafxapplication1.remote;

public class RemoteTerminalDemo {

    public static void main(String[] args) throws Exception {

        RemoteTerminalService terminal =
                new RemoteTerminalService(
                        "localhost",   // Docker mapped to localhost
                        4848,          // SSH port of soft40051-partition
                        "ntu-user",
                        "password"     // <-- same password as manual SSH
                );

        System.out.println(
                terminal.executeCommand("whoami")
        );

        System.out.println(
                terminal.executeCommand("hostname")
        );

        System.out.println(
                terminal.executeCommand("ls -la")
        );

        System.out.println(
                terminal.executeCommand("pwd")
        );
    }
}
