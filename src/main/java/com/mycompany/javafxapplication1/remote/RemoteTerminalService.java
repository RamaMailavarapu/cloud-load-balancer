package com.mycompany.javafxapplication1.remote;

import com.jcraft.jsch.*;

import java.io.ByteArrayOutputStream;
import java.util.Properties;

public class RemoteTerminalService {

    private final String host;
    private final int port;
    private final String username;
    private final String password;

    public RemoteTerminalService(String host, int port,
                                 String username, String password) {
        this.host = host;
        this.port = port;
        this.username = username;
        this.password = password;
    }

    /**
     * Requirement 18:
     * Execute a command inside a remote container via SSH
     */
    public CommandResult executeCommand(String command) throws Exception {

        JSch jsch = new JSch();
        Session session = jsch.getSession(username, host, port);
        session.setPassword(password);

        Properties config = new Properties();
        config.put("StrictHostKeyChecking", "no"); // for coursework/demo
        session.setConfig(config);

        session.connect(5000);

        ChannelExec channel = (ChannelExec) session.openChannel("exec");
        channel.setCommand(command);

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ByteArrayOutputStream error = new ByteArrayOutputStream();

        channel.setOutputStream(output);
        channel.setErrStream(error);

        channel.connect();

        while (!channel.isClosed()) {
            Thread.sleep(100);
        }

        int exitCode = channel.getExitStatus();

        channel.disconnect();
        session.disconnect();

        return new CommandResult(
                exitCode,
                output.toString(),
                error.toString()
        );
    }
}
