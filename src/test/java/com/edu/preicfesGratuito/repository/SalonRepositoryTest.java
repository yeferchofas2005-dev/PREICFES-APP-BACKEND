package com.edu.preicfesGratuito.repository;

import com.edu.preicfesGratuito.entity.Nodo;
import com.edu.preicfesGratuito.entity.Salon;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class SalonRepositoryTest {

    @Autowired
    private SalonRepository salonRepository;

    @Autowired
    private NodoRepository nodoRepository;

    @Test
    void consultasYConteosAgregadosPorNodo_funcionanContraMySql() {
        Nodo kennedy = nodoRepository.findById(1L).orElseThrow();

        Salon s1 = salonRepository.saveAndFlush(Salon.builder()
                .nodo(kennedy)
                .nombre("Aula Prueba 901")
                .capacidad(40)
                .activo(true)
                .build());
        salonRepository.saveAndFlush(Salon.builder()
                .nodo(kennedy)
                .nombre("Aula Prueba 902")
                .capacidad(25)
                .activo(false)
                .build());

        assertThat(salonRepository.existsByNodoIdNodoAndNombreIgnoreCase(1L, "aula prueba 901")).isTrue();
        assertThat(salonRepository.existsByNodoIdNodoAndNombreIgnoreCaseAndIdSalonNot(
                1L, "Aula Prueba 901", s1.getIdSalon())).isFalse();

        List<Salon> lista = salonRepository.findByNodoIdNodoOrderByNombreAsc(1L);
        assertThat(lista).extracting(Salon::getNombre)
                .contains("Aula Prueba 901", "Aula Prueba 902");

        List<SalonConteoProjection> conteos = salonRepository.countSalonesPorNodo();
        assertThat(conteos).anySatisfy(c -> {
            assertThat(c.getIdNodo()).isEqualTo(1L);
            assertThat(c.getTotalSalones()).isGreaterThanOrEqualTo(2L);
            assertThat(c.getSalonesActivos()).isGreaterThanOrEqualTo(1L);
        });
    }
}
