package teamchat;

public class Message {
    private long id;
    private String sender;
    private String content;
    private String protocol; // "CUSTOM" or "JSON"
    private long timestamp;
    private String room = "General";

    public Message() {
        this.timestamp = System.currentTimeMillis();
    }

    public Message(String sender, String content, String protocol) {
        this.sender = sender;
        this.content = content;
        this.protocol = protocol;
        this.timestamp = System.currentTimeMillis();
    }

    public Message(long id, String sender, String content, String protocol, long timestamp) {
        this.id = id;
        this.sender = sender;
        this.content = content;
        this.protocol = protocol;
        this.timestamp = timestamp;
    }

    public Message(long id, String sender, String content, String protocol, long timestamp, String room) {
        this(id, sender, content, protocol, timestamp);
        this.room = room;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getSender() {
        return sender;
    }

    public void setSender(String sender) {
        this.sender = sender;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getProtocol() {
        return protocol;
    }

    public void setProtocol(String protocol) {
        this.protocol = protocol;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public String getRoom() {
        return room;
    }

    public void setRoom(String room) {
        this.room = room;
    }
}
