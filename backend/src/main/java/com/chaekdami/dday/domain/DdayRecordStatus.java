package com.chaekdami.dday.domain;

public enum DdayRecordStatus {
    READ,
    PROTECTED;

    public String code() {
        return name().toLowerCase();
    }
}
