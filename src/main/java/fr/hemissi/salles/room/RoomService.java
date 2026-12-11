package fr.hemissi.salles.room;

import fr.hemissi.salles.booking.Booking;
import fr.hemissi.salles.booking.BookingRepository;
import fr.hemissi.salles.web.Dtos.RoomRequest;
import fr.hemissi.salles.web.Errors;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RoomService {
    private final RoomRepository rooms;
    private final BookingRepository bookings;

    public RoomService(RoomRepository rooms, BookingRepository bookings) {
        this.rooms = rooms;
        this.bookings = bookings;
    }

    @Transactional
    public Room create(RoomRequest req) {
        if (rooms.existsByNameIgnoreCase(req.name())) throw new Errors.Conflict("Une salle « " + req.name() + " » existe déjà");
        return rooms.save(new Room(req.name(), req.capacity()));
    }

    @Transactional(readOnly = true)
    public List<Room> all() { return rooms.findAll(); }

    @Transactional(readOnly = true)
    public Room get(Long id) { return rooms.findById(id).orElseThrow(() -> new Errors.NotFound("Salle " + id + " introuvable")); }

    @Transactional
    public void delete(Long id) {
        Room room = get(id);
        if (bookings.existsByRoomIdAndStatusAndEndTimeAfter(id, Booking.Status.ACTIVE, LocalDateTime.now())) {
            throw new Errors.Conflict("La salle a des réservations à venir : annulez-les d'abord");
        }
        rooms.delete(room);
    }
}
