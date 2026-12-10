package com.shockWave.networking;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.HttpURLConnection;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.net.URI;
import java.net.URL;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.LinkedBlockingQueue;

import com.shockWave.Game;
import com.shockWave.engine.EngineCalculator;
import com.shockWave.networking.PacketManager.PacketPurpose;
import com.shockWave.savers.Settings;
import com.shockWave.server.Server;
import com.shockWave.server.ServerPacketPurpose;

public class ServerSocketManager {
    private static ArrayList<String> forbiddenWords = null;

    public ServerSocket serverSocket = null;
    private int port;

    public LinkedBlockingQueue<ComplexPacketPurpose> packetsToGenerate = new LinkedBlockingQueue<>();
    public LinkedBlockingQueue<Packet> packetsToSend = new LinkedBlockingQueue<>();
    public LinkedBlockingQueue<Packet> packetsReceived = new LinkedBlockingQueue<>();
    public LinkedBlockingQueue<Packet> packetsForDevice = new LinkedBlockingQueue<>(); // This will hold packets for the client that is on this device

    public ArrayList<ServerSocketHandler> sockets = new ArrayList<>();
    public ArrayList<ServerSocketHandler> disconnectedSockets = new ArrayList<>();
    
    public DatagramSocket datagramSocket = null;
    public DataInputStream datagramStreamIn = null;
    public DataOutputStream datagramStreamOut = null;

    public int acceptSocketsThreadPOR = 10; // POR stands for Proof Of Running


    public ServerSocketManager(int port) {
        this.port = port;
    }
    public void shutDown() {
        if (datagramSocket != null) {datagramSocket.close();}
        for (ServerSocketHandler socket : sockets) {
            socket.closeStreams();
        }
    }
    public void startShutDown() {
        for (int i = sockets.size() - 1; i >= 0; i--) {
            Game.server.playerManager.removePlayer((short)sockets.get(i).clientID);
            sockets.get(i).startShutDown();
            disconnectedSockets.add(sockets.get(i));
            sockets.remove(i);
        }
    }
    public boolean isReadyToShutDown() {
        for (ServerSocketHandler handler : disconnectedSockets) {
            if (handler.isReadyToShutDown() == false) {
                return false;
            }
        }
        return true;
    }
    public void finishShutDown() {
        for (ServerSocketHandler handler : disconnectedSockets) {
            handler.finishShutDown();
        }
    }
    public void disconnectSocket(int clientID) {
        for (int i = sockets.size() - 1; i >= 0; i--) {
            ServerSocketHandler handler = sockets.get(i);
            if (handler.isLinkedToClientOnDevice == false && handler.clientID == clientID) {
                handler.closeStreams();
                sockets.remove(i);
            }
        }
    }
    public void openPort() {
        // Socket
        if (serverSocket == null) {
            try {
                serverSocket = new ServerSocket(port);
                serverSocket.setSoTimeout(5000);
                new Thread(() -> {acceptClients();}).start();
                System.out.println("Successfully opened port " + port + " in ServerSocketManager.openPort()");
            } catch(IOException e) {
                System.out.println("Failed to create ServerSocket with port \"" + port + "\" in ServerSocketManager.openPort()");
            }
        } else {
            System.out.println("Port is already open in ServerSocketManager.openPort()! Previous port: " + serverSocket.getLocalPort() + ", new port: " + port);
        }

        // Datagram Socket
        if (datagramSocket == null) {
            try {
                // Create Datagram Socket
                datagramSocket = new DatagramSocket();
                // Start a new thread receiving packets
                new Thread(() -> {receiveDatagramPackets();}).start();
            } catch (SocketException e) {
                System.out.println("Socket Exception Occurred in ServerSocketManager.openPort()!");
                EngineCalculator.printExceptionInfo(e);
            }
        }
    }


    public void update() {
        for (int i = sockets.size() - 1; i >= 0; i--) {
            ServerSocketHandler handler = sockets.get(i);
            if (handler.lastPacketReceiveTime != 0 && (System.currentTimeMillis() - handler.lastPacketReceiveTime) / 1000 > 10) {
                Game.server.playerManager.removePlayer((short)handler.clientID);
                disconnectedSockets.add(handler);
                sockets.remove(i);
                handler.startShutDown();
            }
        }
        for (int i = disconnectedSockets.size() - 1; i >= 0; i--) {
            if (disconnectedSockets.get(i).isReadyToShutDown()) {
                disconnectedSockets.get(i).finishShutDown();
                disconnectedSockets.remove(i);
            }
        }
    }

    
    public void receiveDevicePackets() {
        for (ServerSocketHandler handler : sockets) {
            handler.receiveDevicePackets();
        }
    }
    
    private void receiveDatagramPackets() { // !!! !WARNING! this method occupies the thread until the server goes offline!!!
        while (Game.server.shouldStopServer == false) {
            try {
                // Create byte array
                byte[] reveiveBuffer = new byte[1024];
                DatagramPacket incomingPacket = new DatagramPacket(reveiveBuffer, reveiveBuffer.length);

                // Wait for data (blocks execution)
                datagramSocket.receive(incomingPacket);

                // Get who sent the packet (what address and port)
                InetAddress clientAddress = incomingPacket.getAddress();
                int clientPort = incomingPacket.getPort();

                // Read the data out of the packet
                ByteArrayInputStream byteStream = new ByteArrayInputStream(incomingPacket.getData(), 0, incomingPacket.getLength());
                DataInputStream inputStream = new DataInputStream(byteStream);

                // Package the data into custom packets for later handling
                for (Packet packet : PacketManager.readPacketsFromInputStream(inputStream, getClientID(clientAddress, clientPort), new PacketWrapper(null))) {
                    packetsReceived.add(packet);
                }
            } catch (IOException e) {
                if (Game.server != null && Game.server.shouldStopServer == false) { // Don't print warnings if server is shutting down
                    System.out.println("Failed to receive packet in ServerSocketManager.receiveDatagramPackets()");
                    EngineCalculator.printExceptionInfo(e);
                }
            }
        }
    }
    
    private void acceptClients() { // !!! !WARNING! this method occupies the thread until the server goes offline!!!
        while (Game.server != null && Game.server.shouldStopServer == false) {
            acceptSocketsThreadPOR = EngineCalculator.getPOR();
            try {
                Socket newClientSocket = serverSocket.accept();
                newClientSocket.setSoTimeout(5000);
                int playerID = Server.getNewPlayerID();
                sockets.add(new ServerSocketHandler(newClientSocket, playerID));
                System.out.println("Accepted Client with id " + playerID);
            } catch (IOException ignore) {}
        }
        try {
            serverSocket.close();
            //serverSocket.setReuseAddress(true);
        } catch (IOException e) {
            System.out.println("Failed to close serverSocket in ServerSocketManager.acceptClients()!");
        }
    }

    public void handleSendingPackets() {
        // Create packet lists
        ArrayList<Packet> packets = new ArrayList<>();
        Map<Integer, ArrayList<Packet>> datagramPackets = new LinkedHashMap<Integer, ArrayList<Packet>>();
        Map<Integer, ArrayList<Packet>> socketPackets =  new LinkedHashMap<Integer, ArrayList<Packet>>();

        packetsToSend.drainTo(packets);

        //if (packets.size() > 0) {System.out.println("Beore On Server: " + packets);}

        // Separate packets with id -1 from others and delete them from packets
        ArrayList<Packet> multiDirectedPackets = new ArrayList<>();
        for (int i = 0; i < packets.size(); i++) {
            if (packets.get(i).toFromID == -1) {
                multiDirectedPackets.add(packets.get(i));
                packets.remove(i);
            }
        }
        //if (packets.size() > 0) {System.out.println("Middle 1 On Server: " + packets);}
        for (Packet packet : multiDirectedPackets) {
            for (ServerSocketHandler handler : sockets) {
                packet.toFromID = handler.clientID;
                //System.out.println("Set new toFromID for packet. clientID: " + handler.clientID + ", toFromID: " + packet.toFromID);
                packets.add(EngineCalculator.getNewPacket(packet));
            }
        }
        
        //if (packets.size() > 0) {System.out.println("Middle 2 On Server: " + packets);}

        // Separate packets into different lists and assign targeted client IDs
        for (Packet packet : packets) {
            if (EngineCalculator.enumToShort(PacketPurpose.class, EngineCalculator.shortToPacketPurpose(packet.packetPurpose)) <= EngineCalculator.enumToShort(PacketPurpose.class, PacketPurpose.DISCONNECT)) {
                if (socketPackets.containsKey(packet.toFromID) == false) {
                    socketPackets.put(packet.toFromID, new ArrayList<>());
                }
                socketPackets.get(packet.toFromID).add(packet);
            } else {
                if (datagramPackets.containsKey(packet.toFromID) == false) {
                    datagramPackets.put(packet.toFromID, new ArrayList<>());
                }
                datagramPackets.get(packet.toFromID).add(packet);
            }
        }

        // Add the sockets that are for everyone to each arrayList
        // if (socketPackets.containsKey(-1)) {
        //     for (ServerSocketHandler handler : sockets) {
        //         System.out.println("  Sorting Socket Packet with purpose: " + socketPackets.get(-1).get(0).packetPurpose + " to id " + handler.clientID);
        //         if (socketPackets.containsKey(handler.clientID)) {
        //             socketPackets.get(handler.clientID).addAll(EngineCalculator.getNewPacketList(socketPackets.get(-1)));
        //         } else {
        //             socketPackets.put(handler.clientID, EngineCalculator.getNewPacketList(socketPackets.get(-1)));
        //         }
        //     }
        //     socketPackets.remove(-1);
        // }
        // if (datagramPackets.containsKey(-1)) {
        //     for (ServerSocketHandler handler : sockets) {
        //         System.out.println("  Sorting Datagram Packet with purpose: " + datagramPackets.get(-1).get(0).packetPurpose + " to id " + handler.clientID);
        //         if (datagramPackets.containsKey(handler.clientID)) {
        //             datagramPackets.get(handler.clientID).addAll(EngineCalculator.getNewPacketList(datagramPackets.get(-1)));
        //         } else {
        //             datagramPackets.put(handler.clientID, EngineCalculator.getNewPacketList(datagramPackets.get(-1)));
        //         }
        //     }
        //     datagramPackets.remove(-1);
        // }

        // Sends each set of packets to the right client using Sockets
        ArrayList<ServerSocketHandler> newSocketList = new ArrayList<>(sockets);
        for (ServerSocketHandler handler : newSocketList) {
            if (socketPackets.containsKey(handler.clientID)) {
                if (handler.isLinkedToClientOnDevice) {
                    packetsForDevice.addAll(socketPackets.get(handler.clientID));
                } else {
                    if (socketPackets.get(handler.clientID).size() > 0) {
                        PacketManager.writePacketsToOutputStream(
                            handler.outputStream,
                            socketPackets.get(handler.clientID)
                        );}
                }
            }
        }


        // Sends each set of packets to the right client using Datagrams
        for (ServerSocketHandler handler : sockets) {
            if (datagramPackets.containsKey(handler.clientID)) {
                if (handler.isLinkedToClientOnDevice) {
                    packetsForDevice.addAll(datagramPackets.get(handler.clientID));
                } else if (datagramPackets.get(handler.clientID).size() > 0) {
                    // Sends with datagram
                    ByteArrayOutputStream byteStream = new ByteArrayOutputStream();

                    try {
                        datagramStreamOut = new DataOutputStream(byteStream);

                        PacketManager.writePacketsToOutputStream(datagramStreamOut, datagramPackets.get(handler.clientID));

                        byte[] buffer = byteStream.toByteArray();
                        
                        DatagramPacket datagramPacket = new DatagramPacket(buffer, buffer.length, handler.clientAddress, handler.clientPort);
                        datagramSocket.send(datagramPacket);
                    } catch (IOException e) {
                        System.out.println("Failed to fill and send Datagram Packet in ServerSocketManager.handleSendingPackets()! Info: ");
                        EngineCalculator.printExceptionInfo(e);
                    }
                    PacketManager.writePacketsToOutputStream(sockets.get(handler.clientID).outputStream, socketPackets.get(handler.clientID));
                }
            }
        }
    }

    public Integer getClientID(InetAddress clientAddress, int clientPort) {
         return getClientID(clientAddress, clientPort, false);
    }
    public Integer getClientID(InetAddress clientAddress, int clientPort, boolean suppressErrors) {
        for (ServerSocketHandler handler : sockets) {
            if (handler.clientAddress == clientAddress && handler.clientPort == clientPort) {
                return handler.clientID;
            }
        }
        if (suppressErrors == false) {
            System.out.println("Could not find ServerSocketHandler in sockets with the address " + clientAddress + " and the port " + clientPort + " in ServerSocketManager.getClientID()!");
            EngineCalculator.printStackTrace();
        }
        return null;
    }
    public ArrayList<Packet> getReceivedPackets() {
        ArrayList<Packet> receivedPackets = new ArrayList<>();

        packetsReceived.drainTo(receivedPackets);
        if (Game.client != null) {Game.client.socketManager.packetsForDevice.drainTo(receivedPackets);}
        return receivedPackets;
    }
    public String getPort() {
        return "" + port;
    }
    public String getLocalAddress() {
        return getLocalIPAddress();
        //try {
        //    String address = InetAddress.getByName("localhost").toString();
        //    return (address.startsWith("localhost/") ? address.split("localhost/")[1] : address) + ":" + port;
        //} catch(UnknownHostException e) {
        //    return "ERROR";
        //}
    }

    public static String getLocalIPAddress() { // This method was generated by Gemini AI.  #AI
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            for (NetworkInterface netInterface : Collections.list(interfaces)) {
                // Skip loopback (127.0.0.1) and inactive/virtual interfaces
                if (netInterface.isLoopback() || !netInterface.isUp() || netInterface.isVirtual()) {
                    continue;
                }
                
                Enumeration<InetAddress> addresses = netInterface.getInetAddresses();
                for (InetAddress address : Collections.list(addresses)) {
                    // Filter for a valid, site-local IPv4 address
                    if (address instanceof Inet4Address && address.isSiteLocalAddress()) {
                        return address.getHostAddress();
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return "Could not determine local IP";
    }
    public String getPublicAddress() { // This method was generated by Gemini AI.  #AI
        // A list of reliable APIs that return *only* the plain-text IP address
        String[] IP_SERVICES = {
            "https://amazonaws.com",
            "https://ipify.org",
            "https://icanhazip.com",
            "https://ipinfo.io"
        };
        Exception lastException = null;

        for (String serviceUrl : IP_SERVICES) {
            try {
                URL url = URI.create(serviceUrl).toURL();
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                
                // CRUCIAL: Set a standard User-Agent header to pretend to be a web browser
                connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)");
                connection.setConnectTimeout(5000); // 5 seconds timeout
                connection.setReadTimeout(5000);

                try (BufferedReader br = new BufferedReader(new InputStreamReader(connection.getInputStream()))) {
                    String result = br.readLine();
                    if (result != null) {
                        result = result.trim();
                        // Verify that what we got back actually looks like an IP address (and not HTML)
                        if (!result.startsWith("<") && (result.contains(".") || result.contains(":"))) {
                            return result; 
                        }
                    }
                }
            } catch (Exception e) {
                lastException = e; // Store exception and try the next service
            }
        }
        return "All IP services failed. Last error: " + (lastException != null ? lastException.getMessage() : "Unknown error");
    }
    public void addPacketToGenerate(PacketPurpose purpose) {
        ComplexPacketPurpose complexPurpose = new ComplexPacketPurpose(purpose);
        if (packetsToGenerate.contains(complexPurpose) == false) {
            packetsToGenerate.add(complexPurpose);
        }
    }
    public void addPacketToGenerate(ComplexPacketPurpose purpose) {
        if (packetsToGenerate.contains(purpose) == false) {
            packetsToGenerate.add(purpose);
        }
    }
}