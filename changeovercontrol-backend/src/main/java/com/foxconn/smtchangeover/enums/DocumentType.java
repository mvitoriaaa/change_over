package com.foxconn.smtchangeover.enums;

import lombok.Getter;

@Getter
public enum DocumentType {
    BOM(
            "B.O.M",
            "bom",
            "bom_sim"
    ),

    WF(
            "WF",
            "wf",
            "wf_sim"
    ),

    FEEDER_LIST(
            "Feeder List",
            "feeder_list",
            "feeder_list_sim"
    ),

    WO(
            "Work Order",
            "wo",
            "wo_sim"
    );

    private final String extension;
    private final String folderMinIO;
    private final String folderMinIOSim;

    DocumentType(String extension, String folderMinIO, String folderMinIOSim) {
        this.extension = extension;
        this.folderMinIO = folderMinIO;
        this.folderMinIOSim = folderMinIOSim;
    }
}