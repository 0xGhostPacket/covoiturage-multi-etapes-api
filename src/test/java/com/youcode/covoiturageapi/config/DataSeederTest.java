package com.youcode.covoiturageapi.config;

import com.youcode.covoiturageapi.repository.ConducteurRepository;
import com.youcode.covoiturageapi.repository.PassagerRepository;
import com.youcode.covoiturageapi.repository.ReservationRepository;
import com.youcode.covoiturageapi.repository.TrajetRepository;
import com.youcode.covoiturageapi.repository.VehiculeRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DataSeederTest {

    @Mock
    private ConducteurRepository conducteurRepository;
    @Mock
    private PassagerRepository passagerRepository;
    @Mock
    private VehiculeRepository vehiculeRepository;
    @Mock
    private TrajetRepository trajetRepository;
    @Mock
    private ReservationRepository reservationRepository;

    @InjectMocks
    private DataSeeder dataSeeder;

    @Test
    @DisplayName("Should skip seeding when database already has at least 5 conducteurs")
    void run_WhenConducteursCountAtLeast5_ShouldReturnEarly() {
        when(conducteurRepository.count()).thenReturn(5L);

        dataSeeder.run();

        verify(conducteurRepository, never()).saveAll(anyList());
        verify(passagerRepository, never()).saveAll(anyList());
        verify(vehiculeRepository, never()).saveAll(anyList());
        verify(trajetRepository, never()).saveAll(anyList());
        verify(reservationRepository, never()).saveAll(anyList());
    }

    @Test
    @DisplayName("Should seed full test data when database has less than 5 conducteurs")
    void run_WhenConducteursCountLessThan5_ShouldSeedDatabase() {
        when(conducteurRepository.count()).thenReturn(0L);

        dataSeeder.run();

        verify(conducteurRepository).saveAll(anyList());
        verify(passagerRepository).saveAll(anyList());
        verify(vehiculeRepository).saveAll(anyList());
        verify(trajetRepository).saveAll(anyList());
        verify(reservationRepository).saveAll(anyList());
    }
}
