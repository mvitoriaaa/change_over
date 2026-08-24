package com.foxconn.smtchangeover.interfaces;

import com.foxconn.smtchangeover.model.Checklist;

public interface ChecklistAprovStatus {
    default ChecklistAprovStatus approved(Checklist checklist) {
        throw new IllegalStateException("Cannot approve from status: " + this);
    }

    default ChecklistAprovStatus rejected(Checklist checklist) {
        throw new IllegalStateException("Cannot reject from status: " + this);
    }

    default ChecklistAprovStatus pending(Checklist checklist) {
        throw new IllegalStateException("Cannot cancel from status: " + this);
    }
}
