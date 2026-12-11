package fr.hemissi.salles.web;

import fr.hemissi.salles.booking.Booking;
import fr.hemissi.salles.room.Room;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

public final class Dtos {
    private Dtos() {}

    public record RoomRequest(@NotBlank @Size(max = 80) String name, @Min(1) @Max(1000) int capacity) {}

    public record RoomResponse(Long id, String name, int capacity) {
        public static RoomResponse of(Room r) { return new RoomResponse(r.getId(), r.getName(), r.getCapacity()); }
    }

    public record BookingRequest(
            @NotBlank @Size(max = 120) String title,
            @NotBlank @Size(max = 80) String organizer,
            @NotNull LocalDateTime start,
            @NotNull LocalDateTime end) {}

    public record BookingResponse(Long id, Long roomId, String title, String organizer,
                                  LocalDateTime start, LocalDateTime end, Booking.Status status) {
        public static BookingResponse of(Booking b) {
            return new BookingResponse(b.getId(), b.getRoom().getId(), b.getTitle(), b.getOrganizer(),
                    b.getStartTime(), b.getEndTime(), b.getStatus());
        }
    }
}
