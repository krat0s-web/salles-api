package fr.hemissi.salles.booking;

import fr.hemissi.salles.room.Room;
import fr.hemissi.salles.room.RoomRepository;
import fr.hemissi.salles.web.Dtos.BookingRequest;
import fr.hemissi.salles.web.Errors;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingService {
    static final Duration MAX_DURATION = Duration.ofHours(8);

    private final BookingRepository bookings;
    private final RoomRepository rooms;

    public BookingService(BookingRepository bookings, RoomRepository rooms) {
        this.bookings = bookings;
        this.rooms = rooms;
    }

    @Transactional
    public Booking book(Long roomId, BookingRequest req) {
        validatePeriod(req.start(), req.end());
        if (req.start().isBefore(LocalDateTime.now())) {
            throw new Errors.Invalid("Le créneau doit commencer dans le futur");
        }
        // verrou sur la salle : deux demandes simultanées pour le même créneau ne peuvent pas passer toutes les deux
        Room room = rooms.findByIdForUpdate(roomId).orElseThrow(() -> new Errors.NotFound("Salle " + roomId + " introuvable"));
        if (bookings.existsOverlap(roomId, req.start(), req.end())) {
            throw new Errors.Conflict("La salle « " + room.getName() + " » est déjà réservée sur ce créneau");
        }
        return bookings.save(new Booking(room, req.title(), req.organizer(), req.start(), req.end()));
    }

    @Transactional(readOnly = true)
    public List<Booking> forDay(Long roomId, LocalDate day) {
        if (!rooms.existsById(roomId)) throw new Errors.NotFound("Salle " + roomId + " introuvable");
        return bookings.findActive(roomId, day.atStartOfDay(), day.plusDays(1).atStartOfDay());
    }

    @Transactional(readOnly = true)
    public List<Room> available(LocalDateTime start, LocalDateTime end, int minCapacity) {
        validatePeriod(start, end);
        return bookings.findAvailable(start, end, minCapacity);
    }

    @Transactional
    public void cancel(Long bookingId) {
        Booking b = bookings.findById(bookingId).orElseThrow(() -> new Errors.NotFound("Réservation " + bookingId + " introuvable"));
        b.cancel(); // annulation logique : l'historique est conservé
    }

    private static void validatePeriod(LocalDateTime start, LocalDateTime end) {
        if (!end.isAfter(start)) throw new Errors.Invalid("La fin doit être après le début");
        if (Duration.between(start, end).compareTo(MAX_DURATION) > 0) {
            throw new Errors.Invalid("Une réservation dure 8 heures au maximum");
        }
    }
}
