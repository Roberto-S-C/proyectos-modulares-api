package mx.udg.cucei.proyectosmodulares.repository;

import mx.udg.cucei.proyectosmodulares.model.NotificationReceiver;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationReceiverRepository extends CrudRepository<NotificationReceiver, Integer> {
    List<NotificationReceiver> findByReceiverIdOrderByNotificationCreatedAtDesc(String receiverId);
}
