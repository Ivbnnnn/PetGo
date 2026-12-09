package ru.mirea.petgo.android.note;

public class RequestNoteDto {

    private String id;
    private String requestId;
    private String authorId;
    private String content;
    private boolean pinned;
    private String createdAt;
    private String updatedAt;

    public RequestNoteDto() {
    }

    public RequestNoteDto(String content) {
        this.content = content;
    }

    public String getId() {
        return id;
    }

    public String getRequestId() {
        return requestId;
    }

    public String getAuthorId() {
        return authorId;
    }

    public String getContent() {
        return content;
    }

    public boolean isPinned() {
        return pinned;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }
}