package kostya.reservation.reservations;


import jakarta.persistence.EntityExistsException;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class ReservationService {

    //private final Map<Long, Reservation> reservationMap;

    private static final Logger log = LoggerFactory.getLogger(ReservationService.class);

    private final ReservationMapper mapper;

    private final ReservationRepository repository;

    //private final AtomicLong idCounter; // long, который корректно работает в многопоточной среде

    public ReservationService(ReservationMapper mapper, ReservationRepository repository) {
        this.mapper = mapper;
        this.repository = repository;
        //this.reservationMap = new HashMap<>();
        //this.idCounter = new AtomicLong();
    }

    public Reservation getReservationById(
            Long id
    ) {
        ReservationEntity reservationEntity = repository.findById(id).orElseThrow(() -> new EntityExistsException(
                "Not found reservation by id = " + id
        ));
        return mapper.toDomain(reservationEntity);
    }

    public List<Reservation> searchAllByFilter(
            ReservationSearchFilter filter
    ) {

        int pageSize = filter.pageSize() != null
                ? filter.pageSize() : 10;

        int pageNumber = filter.pageNumber() != null
                ? filter.pageNumber() : 0;

        var pageable = Pageable.
                ofSize(pageSize).
                withPage(pageNumber);

        List<ReservationEntity> allEntities = this.repository.searchAllByFilter(
                filter.roomId(),
                filter.userId(),
                pageable
        );

        return allEntities.stream().
                map(mapper::toDomain).
                toList();
    }

    public Reservation createReservation(Reservation reservationToCrete){
        if (reservationToCrete.status() != null) {
            throw new IllegalArgumentException("Status Should be empty");
        }

        if (!reservationToCrete.endDate().isAfter(reservationToCrete.startDate())) {
            throw new IllegalArgumentException("Start date must be one day earlier than end date");
        }

        var entityToSave = mapper.toEntity(reservationToCrete);
        entityToSave.setStatus(ReservationStatus.PENDING);

        var reservationEntity = repository.save(entityToSave);

        return mapper.toDomain(reservationEntity);
    }

    public Reservation updateReservation(Long id, Reservation reservationToUpdate) {

        var reservationEntity = repository.findById(id).
                orElseThrow(() -> new EntityExistsException(
                        "Not found reservation by id = " + id
                ));

        if (reservationEntity.getStatus() != ReservationStatus.PENDING) {
            throw new IllegalStateException(
                "Cannot modify reservation with status: " + reservationEntity.getStatus());
        }

        if (!reservationToUpdate.endDate().isAfter(reservationToUpdate.startDate())) {
            throw new IllegalArgumentException("Start date must be one day earlier than end date");
        }

        var reservationToSave = mapper.toEntity(reservationToUpdate);
        reservationToSave.setId(reservationToUpdate.id());
        reservationToSave.setStatus(ReservationStatus.PENDING);

        var updatedReservation = repository.save(reservationToSave);

        return mapper.toDomain(updatedReservation);

    }
    @Transactional
    public void cancelReservation(Long id) {
        var reservation = repository.findById(id).orElseThrow(()->
                new EntityNotFoundException("Not found reservation by id = " + id));
        if (reservation.getStatus().equals(ReservationStatus.APPROVED)) {
            throw new IllegalStateException("Cannot cancel approve reservation. Please contact with manager");
        }
        if (reservation.getStatus().equals(ReservationStatus.CANCELED)) {
            throw new IllegalStateException("Cannot cancel the reservation. The reservation was already canceled");
        }
        repository.setStatus(id, ReservationStatus.CANCELED);
        log.info("Successfully canceled reservation with id = {}", id);
    }

    public Reservation approveReservation(Long id) {
        var reservationEntity = repository.findById(id).
                orElseThrow(() -> new EntityExistsException(
                        "Not found reservation by id = " + id
                ));

        if (reservationEntity.getStatus() != ReservationStatus.PENDING) {
            throw new IllegalStateException("Cannot approve reservation with status: " + reservationEntity.getStatus());
        }

        var isConflict = this.isReservationConflict(
                reservationEntity.getRoomId(),
                reservationEntity.getStartDate(),
                reservationEntity.getEndDate()
        );

        if (isConflict) {
            throw new IllegalStateException("Cannot approve reservation by conflict");
        }

        reservationEntity.setStatus(ReservationStatus.APPROVED);

        repository.save(reservationEntity);

        return mapper.toDomain(reservationEntity);

    }

    private boolean isReservationConflict(
            Long roomId,
            LocalDate startDate,
            LocalDate endDate
    ) {
        List<Long> conflictingIds = repository.findConflictReservationsIds(
                roomId,
                startDate,
                endDate,
                ReservationStatus.APPROVED
        );

        if (conflictingIds.isEmpty()) {
            return false;
        }
        log.info("Conflicting with ids={}", conflictingIds);
        return true;

    }


}
