package fr.hemissi.salles.booking;

import fr.hemissi.salles.room.Room;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "bookings", indexes = @Index(name = "idx_booking_room_start", columnList = "room_id, startTime"))
public class Booking {
    public enum Status { ACTIVE, CANCELLED }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id")
    private Room room;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String organizer;

    @Column(nullable = false)
    private LocalDateTime startTime;

    @Column(nullable = false)
    private LocalDateTime endTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.ACTIVE;

    protected Booking() {}

    public Booking(Room room, String title, String organizer, LocalDateTime startTime, LocalDateTime endTime) {
        this.room = room;
        this.title = title;
        this.organizer = organizer;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public void cancel() { this.status = Status.CANCELLED; }

    public Long getId() { return id; }
    public Room getRoom() { return room; }
    public String getTitle() { return title; }
    public String getOrganizer() { return organizer; }
    public LocalDateTime getStartTime() { return startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public Status getStatus() { return status; }
}
