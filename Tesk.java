package com.example.tesk;

public class Tesk {
    private int id;
    private String title;
    private String date;
    private String description;
    private boolean isCompleted;
    private boolean isSelected;
    private String time;
    private int priority; // 0: منخفض, 1: متوسط, 2: عالي, 3: عاجل

    // ثوابت الأهمية
    public static final int PRIORITY_LOW = 0;
    public static final int PRIORITY_MEDIUM = 1;
    public static final int PRIORITY_HIGH = 2;
    public static final int PRIORITY_URGENT = 3;

    // Constructors
    public Tesk() {
        this.title = "";
        this.description = "";
        this.date = "";
        this.time = "";
        this.isCompleted = false;
        this.isSelected = false;
        this.priority = PRIORITY_MEDIUM; // أهمية افتراضية
    }

    public Tesk(String title) {
        this.title = (title != null) ? title : "";
        this.description = "لا يوجد";
        this.isCompleted = false;
        this.isSelected = false;
        this.date = java.text.DateFormat.getDateTimeInstance().format(new java.util.Date());
        this.time = "";
        this.priority = PRIORITY_MEDIUM;
    }

    public Tesk(String title, String description) {
        this.title = (title != null) ? title : "";
        this.description = (description != null) ? description : "لا يوجد";
        this.isCompleted = false;
        this.isSelected = false;
        this.date = java.text.DateFormat.getDateTimeInstance().format(new java.util.Date());
        this.time = "";
        this.priority = PRIORITY_MEDIUM;
    }

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getTitle() {
        return title != null ? title : "";
    }
    public void setTitle(String title) {
        this.title = (title != null) ? title : "";
    }

    public String getDescription() {
        return description != null ? description : "";
    }
    public void setDescription(String description) {
        this.description = (description != null) ? description : "";
    }

    public String getDate() {
        return date != null ? date : "";
    }
    public void setDate(String date) {
        this.date = (date != null) ? date : "";
    }

    public boolean isCompleted() { return isCompleted; }
    public void setCompleted(boolean completed) { isCompleted = completed; }

    public boolean isSelected() { return isSelected; }
    public void setSelected(boolean selected) { isSelected = selected; }

    public String getTime() {
        return time != null ? time : "";
    }
    public void setTime(String time) {
        this.time = (time != null) ? time : "";
    }

    // الجديد: خاصية الأهمية
    public int getPriority() { return priority; }
    public void setPriority(int priority) {
        this.priority = priority;
    }

    // دالة للحصول على اسم الأهمية
    public String getPriorityName() {
        switch (priority) {
            case PRIORITY_LOW: return "منخفض";
            case PRIORITY_MEDIUM: return "متوسط";
            case PRIORITY_HIGH: return "عالي";
            case PRIORITY_URGENT: return "عاجل";
            default: return "متوسط";
        }
    }

    // دالة للحصول على لون الأهمية
    public int getPriorityColor() {
        switch (priority) {
            case PRIORITY_LOW: return R.color.priority_low;
            case PRIORITY_MEDIUM: return R.color.priority_medium;
            case PRIORITY_HIGH: return R.color.priority_high;
            case PRIORITY_URGENT: return R.color.priority_urgent;
            default: return R.color.priority_medium;
        }
    }
}