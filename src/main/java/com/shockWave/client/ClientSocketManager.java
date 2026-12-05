package com.shockWave.client;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.concurrent.LinkedBlockingQueue;

import com.shockWave.Game;
import com.shockWave.engine.EngineCalculator;
import com.shockWave.networking.ComplexPacketPurpose;
import com.shockWave.networking.Packet;
import com.shockWave.networking.PacketManager;
import com.shockWave.networking.PacketWrapper;
import com.shockWave.networking.PacketManager.PacketPurpose;

public class ClientSocketManager {
    
    // Server Connection Stuff
    public boolean isHost = false;
    public boolean isConnected = false;
    public volatile boolean shouldShutDown = false;
    public volatile boolean isPacketReceivingThreadRunning = false;
    public volatile boolean isDatagramPacketReceivingThreadRunning = false;

    public InetAddress serverAddress = null;
    public Integer serverPort = null; // accepts null

    // Socket Stuff
    private Socket socket = null;
    private DataInputStream socketInputStream = null;
    private DataOutputStream socketOutputStream = null;

    // Datagram Socket Stuff
    private DatagramSocket datagramSocket = null;
    private DataInputStream datagramInputStream = null;
    private DataOutputStream datagramOutputStream = null;

    // Packet List Stuff
    private PacketWrapper splitPacketWrapper = new PacketWrapper(null);
    public LinkedBlockingQueue<ComplexPacketPurpose> packetsToGenerate = new LinkedBlockingQueue<>();
    public LinkedBlockingQueue<Packet> packetsToSend = new LinkedBlockingQueue<>();
    public LinkedBlockingQueue<Packet> packetsReceived = new LinkedBlockingQueue<>();
    public LinkedBlockingQueue<Packet> packetsForDevice = new LinkedBlockingQueue<>(); // This will hold packets for the server if it is on this device

    public ClientSocketManager(InetAddress serverAddress, Integer serverPort) {
        this.serverAddress = serverAddress;
        this.serverPort = serverPort;
        startSocket();
    }
    public ClientSocketManager() {
        isHost = true;
        isConnected = true;
    }

    private void startSocket() {
        try {
            socket = new Socket();
            socket.setSoTimeout(5000);
            socket.connect(new InetSocketAddress(serverAddress, serverPort), 5000);
            socketInputStream = new DataInputStream(socket.getInputStream());
            socketOutputStream = new DataOutputStream(socket.getOutputStream());
            
            new Thread(() -> {receivePackets();}).start();
            isConnected = true;
        } catch (IOException e) {
            System.out.println("Failed to open socket, inputStream, or outputStream in ClientSocketManager.startSocket()!");
            EngineCalculator.printExceptionInfo(e);
            isConnected = false;
        }
        // Datagram Socket
        if (datagramSocket == null) {
            try {
                // Create Datagram Socket
                datagramSocket = new DatagramSocket();
                datagramSocket.setSoTimeout(5000);
                // Start a new thread receiving packets
                new Thread(() -> {receiveDatagramPackets();}).start();
            } catch (SocketException e) {
                System.out.println("Socket Exception Occurred in ServerSocketManager.openPort()!");
                EngineCalculator.printExceptionInfo(e);
            }
        }
    }

    public void shutDown() {
        shouldShutDown = true;
        System.out.println("ClientSocketManager.shutDown() has been called!");
        // idk what else to do at the moment
    }
    public boolean isReadyToShutDown() {
        return !isPacketReceivingThreadRunning && !isDatagramPacketReceivingThreadRunning;
    }


    public ArrayList<Packet> getReceivedPackets() { // This method drains the packetsReceived list to an arraylist and returns it - Meant for use by Client.java
        
        ArrayList<Packet> receivedPackets = new ArrayList<>();

        if (isHost) {
            Game.server.socketManager.packetsForDevice.drainTo(receivedPackets); // Get packets from server by accessing it locally
        } else {
            packetsReceived.drainTo(receivedPackets); // Get packets from list of received packets
        }
        return receivedPackets;
    }
    public void sendPackets() {

        // This sends them via Sockets and DatagramSockets or puts them in packetsForDevice
        if (isHost) {
            packetsToSend.drainTo(packetsForDevice);
        } else {
            ArrayList<Packet> packets = new ArrayList<>();
            ArrayList<Packet> datagramPackets = new ArrayList<>();
            ArrayList<Packet> socketPackets = new ArrayList<>();

            packetsToSend.drainTo(packets);

            // This separates packets into groups for Sockets and for DatagramSockets
            for (Packet packet : packets) {
                if (EngineCalculator.enumToShort(PacketPurpose.class, EngineCalculator.shortToPacketPurpose(packet.packetPurpose)) <= EngineCalculator.enumToShort(PacketPurpose.class, PacketPurpose.DISCONNECT)) {
                    socketPackets.add(packet);
                } else {
                    datagramPackets.add(packet);
                }
            }

            if (datagramPackets.isEmpty() == false) {
                // Send packets with DatagramSocket
                ByteArrayOutputStream byteStream = new ByteArrayOutputStream();
                try {
                    datagramOutputStream = new DataOutputStream(byteStream);

                    PacketManager.writePacketsToOutputStream(datagramOutputStream, datagramPackets);

                    byte[] buffer = byteStream.toByteArray();
                    
                    DatagramPacket datagramPacket = new DatagramPacket(buffer, buffer.length, serverAddress, serverPort);
                    datagramSocket.send(datagramPacket);
                } catch (IOException e) {
                    System.out.println("Failed to fill and send Datagram Packet in ServerSocketManager.handleSendingPackets()! Info: ");
                    EngineCalculator.printExceptionInfo(e);
                }
            }

            if (socketPackets.isEmpty() == false) {
                PacketManager.writePacketsToOutputStream(socketOutputStream, socketPackets);
                
            }
        }
    }

    private void receivePackets() { // !!! !WARNING! this method occupies the thread until the server goes offline!!!
        isPacketReceivingThreadRunning = true;

        while (shouldShutDown == false) {
            if (socket.isConnected()) {
                ArrayList<Packet> packets = PacketManager.readPacketsFromInputStream(socketInputStream, -1, splitPacketWrapper);
                for (Packet packet : packets) {
                    packetsReceived.add(packet);
                }
            }
        }
        
        // Thread is about to end, set variable to indicate that this thread is stopped
        isPacketReceivingThreadRunning = true;
    }
    private void receiveDatagramPackets() { // !!! !WARNING! this method occupies the thread until the server goes offline!!!
        isDatagramPacketReceivingThreadRunning = true;

        while (shouldShutDown == false) {
            try {
                // Create byte array
                byte[] reveiveBuffer = new byte[1024];
                DatagramPacket incomingPacket = new DatagramPacket(reveiveBuffer, reveiveBuffer.length);

                // Wait for data (blocks execution)
                datagramSocket.receive(incomingPacket);

                // Get who sent the packet (what address and port)
                //InetAddress clientAddress = incomingPacket.getAddress();
                //int clientPort = incomingPacket.getPort();

                // Read the data out of the packet
                ByteArrayInputStream byteStream = new ByteArrayInputStream(incomingPacket.getData(), 0, incomingPacket.getLength());
                DataInputStream inputStream = new DataInputStream(byteStream);

                // Package the data into custom packets for later handling
                ArrayList<Packet> packets = PacketManager.readPacketsFromInputStream(inputStream, -1, new PacketWrapper(null)); // From server so senderID is -1
                
                for (Packet packet : packets) {
                    packetsReceived.add(packet);
                }
                                
            } catch (IOException e) {
                if (shouldShutDown == false && e.getMessage().contains("Receive timed out") == false) { // Only print the error if the client is not supposed to be shutting down
                    System.out.println("Failed to receive packet in ClientSocketManager.receiveDatagramPackets()");
                    EngineCalculator.printExceptionInfo(e);
                }
            }
        }

        isDatagramPacketReceivingThreadRunning = false;
    }
    public void addPurposeToGenerate(PacketPurpose purpose) {
        ComplexPacketPurpose complexPurpose = new ComplexPacketPurpose(purpose);
        if (packetsToGenerate.contains(complexPurpose) == false) {
            packetsToGenerate.add(complexPurpose);
        }
    }
    public void addPurposeToGenerate(ComplexPacketPurpose complexPurpose) {
        if (packetsToGenerate.contains(complexPurpose) == false) { // Doesn't send the EXACT same ComplexPacketPurpose
            packetsToGenerate.add(complexPurpose);
        }
    }
}
