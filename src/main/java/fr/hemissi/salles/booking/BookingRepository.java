package fr.hemissi.salles.booking;

import fr.hemissi.salles.room.Room;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    /** Deux créneaux se chevauchent si chacun commence avant la fin de l'autre (bornes exclues : 10-11 et 11-12 sont compatibles). */
    @Query("""
        select count(b) > 0 from Booking b
        where b.room.id = :roomId and b.status = 'ACTIVE'
          and b.startTime < :end and b.endTime > :start
        """)
    boolean existsOverlap(Long roomId, LocalDateTime start, LocalDateTime end);

    boolean existsByRoomIdAndStatusAndEndTimeAfter(Long roomId, Booking.Status status, LocalDateTime after);

    @Query("""
        select b from Booking b
        where b.room.id = :roomId and b.status = 'ACTIVE'
          and b.startTime < :to and b.endTime > :from
        order by b.startTime
        """)
    List<Booking> findActive(Long roomId, LocalDateTime from, LocalDateTime to);

    @Query("""
        select r from Room r
        where r.capacity >= :minCapacity
          and not exists (
            select 1 from Booking b
            where b.room = r and b.status = 'ACTIVE' and b.startTime < :end and b.endTime > :start)
        order by r.capacity, r.name
        """)
    List<Room> findAvailable(LocalDateTime start, LocalDateTime end, int minCapacity);
}
