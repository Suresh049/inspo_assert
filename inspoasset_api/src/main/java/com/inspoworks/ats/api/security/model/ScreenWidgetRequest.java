package com.inspoworks.ats.api.security.model;

import java.util.List;

public class ScreenWidgetRequest {

    private List<String> screenIds;  
    private boolean widgets;         

    public List<String> getScreenIds() {
        return screenIds;
    }

    public void setScreenIds(List<String> screenIds) {
        this.screenIds = screenIds;
    }

    public boolean isWidgets() {
        return widgets;
    }

    public void setWidgets(boolean widgets) {
        this.widgets = widgets;
    }
}