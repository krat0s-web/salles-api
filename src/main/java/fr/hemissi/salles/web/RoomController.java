package fr.hemissi.salles.web;

import fr.hemissi.salles.booking.BookingService;
import fr.hemissi.salles.room.RoomService;
import fr.hemissi.salles.web.Dtos.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@Tag(name = "Salles et réservations")
public class RoomController {
    private final RoomService rooms;
    private final BookingService bookings;

    public RoomController(RoomService rooms, BookingService bookings) {
        this.rooms = rooms;
        this.bookings = bookings;
    }

    @Operation(summary = "Créer une salle")
    @PostMapping("/rooms")
    public ResponseEntity<RoomResponse> createRoom(@Valid @RequestBody RoomRequest req) {
        RoomResponse r = RoomResponse.of(rooms.create(req));
        return ResponseEntity.created(URI.create("/api/rooms/" + r.id())).body(r);
    }

    @Operation(summary = "Lister les salles")
    @GetMapping("/rooms")
    public List<RoomResponse> listRooms() { return rooms.all().stream().map(RoomResponse::of).toList(); }

    @Operation(summary = "Salles libres sur un créneau, avec une capacité minimale")
    @GetMapping("/rooms/available")
    public List<RoomResponse> available(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end,
            @RequestParam(defaultValue = "1") int minCapacity) {
        return bookings.available(start, end, minCapacity).stream().map(RoomResponse::of).toList();
    }

    @Operation(summary = "Détail d'une salle")
    @GetMapping("/rooms/{id}")
    public RoomResponse getRoom(@PathVariable Long id) { return RoomResponse.of(rooms.get(id)); }

    @Operation(summary = "Supprimer une salle (refusé s'il reste des réservations à venir)")
    @DeleteMapping("/rooms/{id}")
    public ResponseEntity<Void> deleteRoom(@PathVariable Long id) {
        rooms.delete(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Réserver une salle (409 si le créneau est pris)")
    @PostMapping("/rooms/{id}/bookings")
    public ResponseEntity<BookingResponse> book(@PathVariable Long id, @Valid @RequestBody BookingRequest req) {
        BookingResponse b = BookingResponse.of(bookings.book(id, req));
        return ResponseEntity.created(URI.create("/api/bookings/" + b.id())).body(b);
    }

    @Operation(summary = "Réservations actives d'une salle pour un jour")
    @GetMapping("/rooms/{id}/bookings")
    public List<BookingResponse> dayBookings(@PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return bookings.forDay(id, date).stream().map(BookingResponse::of).toList();
    }

    @Operation(summary = "Annuler une réservation")
    @DeleteMapping("/bookings/{id}")
    public ResponseEntity<Void> cancel(@PathVariable Long id) {
        bookings.cancel(id);
        return ResponseEntity.noContent().build();
    }
}
