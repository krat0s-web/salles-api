package fr.hemissi.salles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import fr.hemissi.salles.booking.BookingService;
import fr.hemissi.salles.web.Dtos.BookingRequest;
import fr.hemissi.salles.web.Errors;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest(properties = {"app.seed=false", "spring.datasource.url=jdbc:h2:mem:salles-test;DB_CLOSE_DELAY=-1"})
class SallesApiTests {

    @Autowired WebApplicationContext ctx;
    @Autowired BookingService bookingService;
    MockMvc mvc;

    @BeforeEach
    void setup() { mvc = MockMvcBuilders.webAppContextSetup(ctx).build(); }

    static int counter = 0;

    /** Crée une salle au nom unique et renvoie son id. */
    long newRoom(int capacity) throws Exception {
        String body = mvc.perform(post("/api/rooms").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Salle " + (++counter) + "\",\"capacity\":" + capacity + "}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return Long.parseLong(body.replaceAll(".*\"id\":(\\d+).*", "$1"));
    }

    static String slot(String start, String end) {
        return "{\"title\":\"Point\",\"organizer\":\"Youcef\",\"start\":\"" + start + "\",\"end\":\"" + end + "\"}";
    }

    void book(long room, String start, String end, int expected) throws Exception {
        mvc.perform(post("/api/rooms/" + room + "/bookings").contentType(MediaType.APPLICATION_JSON).content(slot(start, end)))
                .andExpect(status().is(expected));
    }

    @Test
    void overlappingBookingIsRejectedButAdjacentOnesAreAccepted() throws Exception {
        long room = newRoom(6);
        book(room, "2099-03-10T10:00:00", "2099-03-10T11:00:00", 201);
        book(room, "2099-03-10T10:30:00", "2099-03-10T11:30:00", 409);   // chevauche la fin
        book(room, "2099-03-10T09:00:00", "2099-03-10T10:30:00", 409);   // chevauche le début
        book(room, "2099-03-10T10:15:00", "2099-03-10T10:45:00", 409);   // inclus
        book(room, "2099-03-10T11:00:00", "2099-03-10T12:00:00", 201);   // juste après : OK
        book(room, "2099-03-10T09:00:00", "2099-03-10T10:00:00", 201);   // juste avant : OK
    }

    @Test
    void sameSlotInAnotherRoomIsFine() throws Exception {
        long a = newRoom(6), b = newRoom(6);
        book(a, "2099-04-01T10:00:00", "2099-04-01T11:00:00", 201);
        book(b, "2099-04-01T10:00:00", "2099-04-01T11:00:00", 201);
    }

    @Test
    void invalidRequestsGetProblemDetails() throws Exception {
        long room = newRoom(6);
        book(room, "2099-05-01T12:00:00", "2099-05-01T11:00:00", 400);   // fin avant début
        book(room, "2099-05-01T08:00:00", "2099-05-01T17:00:00", 400);   // > 8 h
        book(room, "2001-01-01T10:00:00", "2001-01-01T11:00:00", 400);   // dans le passé
        mvc.perform(post("/api/rooms/" + room + "/bookings").contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.start").exists());
        mvc.perform(post("/api/rooms/9999/bookings").contentType(MediaType.APPLICATION_JSON)
                        .content(slot("2099-05-01T10:00:00", "2099-05-01T11:00:00")))
                .andExpect(status().isNotFound());
    }

    @Test
    void cancelledSlotCanBeBookedAgain() throws Exception {
        long room = newRoom(6);
        String body = mvc.perform(post("/api/rooms/" + room + "/bookings").contentType(MediaType.APPLICATION_JSON)
                        .content(slot("2099-06-01T10:00:00", "2099-06-01T11:00:00")))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long id = Long.parseLong(body.replaceAll(".*\"id\":(\\d+).*", "$1"));
        mvc.perform(delete("/api/bookings/" + id)).andExpect(status().isNoContent());
        book(room, "2099-06-01T10:00:00", "2099-06-01T11:00:00", 201);
        mvc.perform(get("/api/rooms/" + room + "/bookings").param("date", "2099-06-01"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void availabilityFiltersByCapacityAndConflicts() throws Exception {
        long small = newRoom(4), big = newRoom(40);
        book(big, "2099-07-01T14:00:00", "2099-07-01T15:00:00", 201);
        mvc.perform(get("/api/rooms/available").param("start", "2099-07-01T14:30:00").param("end", "2099-07-01T15:30:00").param("minCapacity", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + small + ")]").exists())
                .andExpect(jsonPath("$[?(@.id == " + big + ")]").isEmpty());
        mvc.perform(get("/api/rooms/available").param("start", "2099-07-01T14:30:00").param("end", "2099-07-01T15:30:00").param("minCapacity", "20"))
                .andExpect(jsonPath("$[?(@.id == " + small + ")]").isEmpty());
    }

    @Test
    void roomWithUpcomingBookingCannotBeDeleted() throws Exception {
        long room = newRoom(6);
        book(room, "2099-08-01T10:00:00", "2099-08-01T11:00:00", 201);
        mvc.perform(delete("/api/rooms/" + room)).andExpect(status().isConflict());
        long empty = newRoom(6);
        mvc.perform(delete("/api/rooms/" + empty)).andExpect(status().isNoContent());
        mvc.perform(get("/api/rooms/" + empty)).andExpect(status().isNotFound());
    }

    @Test
    void duplicateRoomNameIsConflict() throws Exception {
        String json = "{\"name\":\"Unique\",\"capacity\":5}";
        mvc.perform(post("/api/rooms").contentType(MediaType.APPLICATION_JSON).content(json)).andExpect(status().isCreated());
        mvc.perform(post("/api/rooms").contentType(MediaType.APPLICATION_JSON).content(json.replace("Unique", "unique")))
                .andExpect(status().isConflict());
    }

    @Test
    void concurrentRequestsForTheSameSlotLetExactlyOnePass() throws Exception {
        long room = newRoom(6);
        int threads = 10;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch go = new CountDownLatch(1);
        AtomicInteger ok = new AtomicInteger(), conflict = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            futures.add(pool.submit(() -> {
                go.await();
                try {
                    bookingService.book(room, new BookingRequest("Course", "x",
                            LocalDateTime.parse("2099-09-01T10:00:00"), LocalDateTime.parse("2099-09-01T11:00:00")));
                    ok.incrementAndGet();
                } catch (Errors.Conflict e) {
                    conflict.incrementAndGet();
                }
                return null;
            }));
        }
        go.countDown();
        for (Future<?> f : futures) f.get(30, TimeUnit.SECONDS);
        pool.shutdown();
        assertThat(ok.get()).isEqualTo(1);
        assertThat(conflict.get()).isEqualTo(threads - 1);
    }
}
