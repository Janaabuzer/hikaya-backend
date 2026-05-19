package org.project.projectstep1zanix.Users;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.project.projectstep1zanix.catalog.Hotel.HotelRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ManagerProfileConsistencyRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ManagerProfileConsistencyRunner.class);

    private final AppUserRepository appUserRepository;
    private final ManagerRepository managerRepository;
    private final HotelRepository hotelRepository;

    public ManagerProfileConsistencyRunner(
            AppUserRepository appUserRepository,
            ManagerRepository managerRepository,
            HotelRepository hotelRepository
    ) {
        this.appUserRepository = appUserRepository;
        this.managerRepository = managerRepository;
        this.hotelRepository = hotelRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        List<AppUser> managerUsers = appUserRepository.findByRole(Role.MANAGER);
        Set<Long> managerUserIds = managerUsers.stream()
                .map(AppUser::getId)
                .collect(Collectors.toSet());

        int created = 0;
        for (AppUser user : managerUsers) {
            if (managerRepository.findByUserId(user.getId()).isEmpty()) {
                Manager manager = new Manager();
                manager.setFullName(displayName(user));
                manager.setUser(user);
                managerRepository.save(manager);
                created++;
            }
        }

        int removed = 0;
        int hotelsUnassigned = 0;
        for (Manager manager : managerRepository.findAll()) {
            AppUser user = manager.getUser();
            boolean stillManager = user != null
                    && user.getId() != null
                    && managerUserIds.contains(user.getId())
                    && user.getRoles() != null
                    && user.getRoles().contains(Role.MANAGER);

            if (!stillManager) {
                hotelsUnassigned += hotelRepository.clearManager(manager.getId());
                managerRepository.delete(manager);
                removed++;
            }
        }

        log.info(
                "Manager profile consistency completed managerUsers={} created={} removed={} hotelsUnassigned={}",
                managerUsers.size(),
                created,
                removed,
                hotelsUnassigned
        );
    }

    private String displayName(AppUser user) {
        if (user.getUsername() != null && !user.getUsername().isBlank()) {
            return user.getUsername();
        }

        if (user.getEmail() != null && !user.getEmail().isBlank()) {
            return user.getEmail();
        }

        return "Manager";
    }
}
