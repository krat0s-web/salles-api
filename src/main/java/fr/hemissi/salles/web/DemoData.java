package fr.hemissi.salles.web;

import fr.hemissi.salles.room.Room;
import fr.hemissi.salles.room.RoomRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Données de démonstration, activées avec app.seed=true. */
@Configuration
public class DemoData {
    @Bean
    @ConditionalOnProperty("app.seed")
    CommandLineRunner seed(RoomRepository rooms) {
        return args -> {
            if (rooms.count() == 0) {
                rooms.save(new Room("Turing", 6));
                rooms.save(new Room("Lovelace", 12));
                rooms.save(new Room("Amphi Hopper", 80));
            }
        };
    }
}
