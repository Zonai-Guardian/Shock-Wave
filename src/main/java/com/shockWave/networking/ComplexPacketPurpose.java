package com.shockWave.networking;

import java.util.ArrayList;
import java.util.Arrays;

import com.shockWave.networking.PacketManager.PacketPurpose;

public class ComplexPacketPurpose {
    public PacketPurpose purpose;
    public ArrayList<Short> targetIDs = new ArrayList<>();
    public Short subjectID = null;

    public ArrayList<PacketType> extraData = new ArrayList<>();

    public ComplexPacketPurpose(PacketPurpose purpose) {
        this.purpose = purpose;
        init();
    }
    public ComplexPacketPurpose(PacketPurpose purpose, Short targetID) {
        this.purpose = purpose;
        this.targetIDs.add(targetID);
        init();
    }
    public ComplexPacketPurpose(PacketPurpose purpose, Short targetID, Short subjectID) {
        this.purpose = purpose;
        this.targetIDs.add(targetID);
        this.subjectID = subjectID;
        init();
    }
    public ComplexPacketPurpose(PacketPurpose purpose, Short targetID, Short subjectID, PacketType[] extraData) {
        this.purpose = purpose;
        this.targetIDs.add(targetID);
        this.subjectID = subjectID;
        this.extraData = new ArrayList<>(Arrays.asList(extraData));
        init();
    }
    public ComplexPacketPurpose(PacketPurpose purpose, Short[] targetIDs) {
        this.purpose = purpose;
        this.targetIDs = new ArrayList<>(Arrays.asList(targetIDs));
        init();
    }
    public ComplexPacketPurpose(PacketPurpose purpose, Short[] targetIDs, Short subjectID) {
        this.purpose = purpose;
        this.targetIDs = new ArrayList<>(Arrays.asList(targetIDs));
        this.subjectID = subjectID;
        init();
    }
    public ComplexPacketPurpose(PacketPurpose purpose, Short[] targetIDs, Short subjectID, PacketType[] extraData) {
        this.purpose = purpose;
        this.targetIDs = new ArrayList<>(Arrays.asList(targetIDs));
        this.subjectID = subjectID;
        this.extraData = new ArrayList<>(Arrays.asList(extraData));
        init();
    }
    private void init() {
        if (targetIDs == null) {
            targetIDs = new ArrayList<>();
            targetIDs.add((short)-1);
        }
        for (int i = 0; i < targetIDs.size(); i++) {
            if (targetIDs.get(i) == null) {targetIDs.set(i, (short) -1);}
        }
        if (subjectID == null) {subjectID = -1;}
        if (extraData == null) {extraData = new ArrayList<>();}
    }


    public <T> void writeData(T type) {
        extraData.add(new PacketType(type));
    }
    public <T> void writeData(byte packetDataType, T type) {
        extraData.add(new PacketType(packetDataType, type));
    }
    public PacketType readData() {
        int index = 0;
        PacketType data = extraData.get(index);
        extraData.remove(index);
        return data;
    }
}
