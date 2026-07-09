package kostya.reservation.reservations;



import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/reservation")
public class ReservationController {

    private static final Logger log = LoggerFactory.getLogger(ReservationController.class);

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService){
        this.reservationService = reservationService;
    }

    @GetMapping("/{id}")
    //@Operation(summary = "Получить reservation по id")
    public ResponseEntity<Reservation> getReservationById(
            @PathVariable("id") Long id
    ) {

        log.info("Called method getReservationById with id = " + id);
        return ResponseEntity.status(HttpStatus.OK).body(reservationService.getReservationById(id));

    }

    @GetMapping()
    //@Operation(summary = "Получить все reservation")
    public ResponseEntity<List<Reservation>> getAllReservations(
            @RequestParam(name = "roomId", required = false) Long roomId,
            @RequestParam(name = "userId", required = false) Long userId,
            @RequestParam(name = "pageSize", required = false) Integer pageSize,
            @RequestParam(name = "pageNumber", required = false) Integer pageNumber
    ) {
        log.info("Called method getAllReservations");
        var filter = new ReservationSearchFilter(
                roomId,
                userId,
                pageSize,
                pageNumber
        );
        return ResponseEntity.ok(reservationService.searchAllByFilter(
                filter
        ));
    }

    @PostMapping()
    //@Operation(summary = "Создать reservation")
    public ResponseEntity<Reservation> createReservation(
            @RequestBody @Valid Reservation reservationToCrete
    ) {
        log.info("Called method createReservation");
        return ResponseEntity.status(HttpStatus.CREATED).
                body(reservationService.createReservation(reservationToCrete));
    }

    @PutMapping("/{id}")
    //@Operation(summary = "Обновить целиком reservation")
    public ResponseEntity<Reservation> updateReservation(
        @PathVariable("id") Long id,
        @RequestBody @Valid Reservation reservationToUpdate
    ) {
        log.info("Was called method updateReservation with id = " + id);
        return ResponseEntity.status(HttpStatus.OK).
                body(reservationService.updateReservation(id, reservationToUpdate));
    }

    @DeleteMapping("/{id}/cancel")
    //@Operation(summary = "Удалить reservation по id")
    public ResponseEntity<Void> deleteReservation(
            @PathVariable("id") Long id
    ) {

        log.info("Was called method deleteReservation with id = " + id);
        reservationService.cancelReservation(id);
        return ResponseEntity.ok().build();

    }

    @PostMapping("/{id}/approve")
    //@Operation(summary = "Подтвердить reservation по id")
    public ResponseEntity<Reservation> approveReservation(
            @PathVariable("id") Long id
    ) {
        log.info("Was called method approveReservation for reservation whitd id = " + id);
        var reservation = reservationService.approveReservation(id);
        return ResponseEntity.status(HttpStatus.OK).
                body(reservation);
    }

}
