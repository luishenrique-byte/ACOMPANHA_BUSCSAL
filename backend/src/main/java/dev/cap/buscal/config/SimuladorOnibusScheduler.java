package dev.cap.buscal.config;

import dev.cap.buscal.database.models.ENUM.UserPerfil;
import dev.cap.buscal.dto.response.*;
import dev.cap.buscal.dto.resquest.PosicaoGpsRequestDto;
import dev.cap.buscal.dto.resquest.UsuarioRequestDto;
import dev.cap.buscal.dto.resquest.ViagemRequestDto;
import dev.cap.buscal.service.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.simulador.ativo", havingValue = "true")
public class SimuladorOnibusScheduler {

    private final RotaService rotaService;
    private final VeiculoService veiculoService;
    private final ViagemService viagemService;
    private final PosicaoGpsService posicaoGpsService;
    private final UsuarioService usuarioService;
    private final PerfilService perfilService;

    private List<double[]> trajetoInterpolado = new ArrayList<>();
    private int indiceAtual = 0;
    private Long viagemAtivaId = null;
    private Long motoristaId = null;
    private int ticksEspera = 0;

    private static final int PASSOS_ENTRE_PONTOS = 2; // Deixa o movimento suave no mapa

    // Executa a cada 3 segundos (3000 ms), começando 10s após o IniciarBanco terminar
    @Scheduled(fixedDelay = 3000, initialDelay = 5000)
    public void executarPasso() {
        try {
            // 1. Se acabou de finalizar uma viagem, aguarda ~9 segundos (3 ciclos) antes de reiniciar
            if (ticksEspera > 0) {
                ticksEspera--;
                return;
            }

            // 2. Carrega e interpola o trajeto na primeira execução
            if (trajetoInterpolado.isEmpty()) {
                carregarTrajeto();
                if (trajetoInterpolado.isEmpty()) return;
            }

            // 3. Inicia uma nova viagem se não houver nenhuma ativa no simulador
            if (viagemAtivaId == null) {
                iniciarNovaViagem();
                if (viagemAtivaId == null) return;
            }

            // 4. Envia a coordenada GPS atual
            double[] coord = trajetoInterpolado.get(indiceAtual);
            posicaoGpsService.registrarPosicao(
                    new PosicaoGpsRequestDto(
                            coord[0],       // latitude
                            coord[1],       // longitude
                            25.0,           // velocidade (km/h ou m/s conforme seu DTO)
                            5.0,
                            viagemAtivaId
                    )
            );

            indiceAtual++;

            // 5. Chegou ao fim do trajeto: finaliza a viagem e prepara o reinício
            if (indiceAtual >= trajetoInterpolado.size()) {
                viagemService.finalizarViagem(viagemAtivaId);
                log.info("[Simulador] Viagem #{} finalizada. Reiniciando em 9 segundos...", viagemAtivaId);
                viagemAtivaId = null;
                indiceAtual = 0;
                ticksEspera = 3;
            }

        } catch (Exception e) {
            log.warn("[Simulador] Aviso no ciclo de telemetria: {}", e.getMessage());
            viagemAtivaId = null;
            indiceAtual = 0;
        }
    }

    private void carregarTrajeto() {
        List<double[]> pontosRota = List.of(
                // ===== Trecho 1: UCSAL INÍCIO -> METRÔ - SENTIDO ACESSO NORTE FINAL =====
                new double[]{-12.947442, -38.412788},
                new double[]{-12.947517, -38.412507},
                new double[]{-12.947798, -38.412253},
                new double[]{-12.948241, -38.411854},
                new double[]{-12.948783, -38.411362},
                new double[]{-12.949454, -38.410651},
                new double[]{-12.950076, -38.410029},
                new double[]{-12.950673, -38.409502},
                new double[]{-12.951273, -38.408952},
                new double[]{-12.951843, -38.408475},
                new double[]{-12.952507, -38.407969},
                new double[]{-12.952976, -38.407731},
                new double[]{-12.952950, -38.407488},
                new double[]{-12.952644, -38.407631},
                new double[]{-12.952198, -38.407916},
                new double[]{-12.951621, -38.408423},
                new double[]{-12.951256, -38.408822},
                new double[]{-12.950840, -38.409207},
                new double[]{-12.950312, -38.409650},
                new double[]{-12.949770, -38.410150},
                new double[]{-12.949373, -38.410533},
                new double[]{-12.948969, -38.410987},
                new double[]{-12.948493, -38.411431},
                new double[]{-12.947876, -38.411981},
                new double[]{-12.947523, -38.412324},
                new double[]{-12.947025, -38.412726},
                new double[]{-12.946701, -38.413060},
                new double[]{-12.946307, -38.413487},
                new double[]{-12.945957, -38.413894},
                new double[]{-12.945539, -38.414529},
                new double[]{-12.945049, -38.415310},
                new double[]{-12.944453, -38.416086},
                new double[]{-12.943820, -38.416986},
                new double[]{-12.943292, -38.417721},
                new double[]{-12.942904, -38.418294},
                new double[]{-12.942781, -38.418742},
                new double[]{-12.942789, -38.419455},
                new double[]{-12.942781, -38.419996},
                new double[]{-12.942680, -38.420464},
                new double[]{-12.942412, -38.420418},
                new double[]{-12.942307, -38.420201},
                new double[]{-12.942375, -38.419930},
                new double[]{-12.942688, -38.419894},
                new double[]{-12.943385, -38.420315},
                new double[]{-12.943897, -38.420700},
                new double[]{-12.944325, -38.421192},
                new double[]{-12.944778, -38.421542},

                // ===== Trecho 2: METRÔ - SENTIDO ACESSO NORTE INÍCIO -> METRÔ - SENTIDO AEROPORTO =====
                new double[]{-12.945144, -38.421770},
                new double[]{-12.945604, -38.421997},
                new double[]{-12.946135, -38.422374},
                new double[]{-12.946524, -38.422659},
                new double[]{-12.947080, -38.423067},
                new double[]{-12.947705, -38.423553},
                new double[]{-12.948136, -38.423873},
                new double[]{-12.948518, -38.424155},
                new double[]{-12.948995, -38.424525},
                new double[]{-12.949408, -38.424836},
                new double[]{-12.949768, -38.425087},
                new double[]{-12.949932, -38.425281},
                new double[]{-12.950017, -38.425563},
                new double[]{-12.949910, -38.425815},
                new double[]{-12.949664, -38.425917},
                new double[]{-12.949388, -38.425775},
                new double[]{-12.949308, -38.425485},
                new double[]{-12.949425, -38.425186},
                new double[]{-12.949565, -38.424986},
                new double[]{-12.949804, -38.424646},
                new double[]{-12.950076, -38.424269},
                new double[]{-12.950316, -38.423970},
                new double[]{-12.950611, -38.423852},
                new double[]{-12.950836, -38.423914},
                new double[]{-12.950996, -38.424076},
                new double[]{-12.950987, -38.424352},
                new double[]{-12.950822, -38.424526},
                new double[]{-12.950570, -38.424603},
                new double[]{-12.950304, -38.424534},
                new double[]{-12.950001, -38.424300},
                new double[]{-12.949444, -38.423901},
                new double[]{-12.948903, -38.423496},
                new double[]{-12.948106, -38.422925},
                new double[]{-12.947296, -38.422337},
                new double[]{-12.946522, -38.421768},
                new double[]{-12.945557, -38.421036},
                new double[]{-12.944948, -38.420486},
                new double[]{-12.944310, -38.419987},
                new double[]{-12.943963, -38.419743},

                // ===== Trecho 3: METRÔ - SENTIDO AEROPORTO -> UCSAL - FINAL =====
                new double[]{-12.943646, -38.419499},
                new double[]{-12.943218, -38.419161},
                new double[]{-12.942982, -38.418899},
                new double[]{-12.942883, -38.418652},
                new double[]{-12.942972, -38.418410},
                new double[]{-12.943192, -38.418099},
                new double[]{-12.943327, -38.417885},
                new double[]{-12.943662, -38.417429},
                new double[]{-12.944080, -38.416817},
                new double[]{-12.944514, -38.416248},
                new double[]{-12.945065, -38.415551},
                new double[]{-12.945530, -38.414945},
                new double[]{-12.945828, -38.414575},
                new double[]{-12.946137, -38.414092},
                new double[]{-12.946393, -38.413658},
                new double[]{-12.946759, -38.413223},
                new double[]{-12.947287, -38.413019}
        );

        List<double[]> pontosCalculados = new ArrayList<>();
        for (int i = 0; i < pontosRota.size() - 1; i++) {
            double[] origem = pontosRota.get(i);
            double[] destino = pontosRota.get(i + 1);

            for (int passo = 0; passo < PASSOS_ENTRE_PONTOS; passo++) {
                double fator = (double) passo / PASSOS_ENTRE_PONTOS;
                double lat = origem[0] + (destino[0] - origem[0]) * fator;
                double lng = origem[1] + (destino[1] - origem[1]) * fator;
                pontosCalculados.add(new double[]{lat, lng});
            }
        }
        // Garante o último ponto exato na entrada da UCSAL
        pontosCalculados.add(pontosRota.get(pontosRota.size() - 1));

        this.trajetoInterpolado = pontosCalculados;
        log.info("[Simulador] Trajeto cíclico UCSAL carregado com {} coordenadas.", trajetoInterpolado.size());
    }

    private void iniciarNovaViagem() {
        List<RotaResponseDto> rotas = rotaService.listarAtivas();
        List<VeiculoResponseDto> veiculos = veiculoService.listarTodos();
        if (rotas.isEmpty() || veiculos.isEmpty()) return;

        Long idMotorista = obterOuCriarMotoristaSimulado();

        ViagemResponseDto viagem = viagemService.iniciarViagem(
                new ViagemRequestDto(
                        idMotorista,
                        rotas.get(0).id(),
                        veiculos.get(0).id()
                )
        );
        this.viagemAtivaId = viagem.id();
        log.info("[Simulador] Nova viagem #{} iniciada automaticamente.", viagemAtivaId);
    }

    private Long obterOuCriarMotoristaSimulado() {
        if (this.motoristaId != null) return this.motoristaId;

        String emailSimulado = "simulado@teste.com";

        // Se já existir no banco (ex: após restart do Render), apenas busca o ID
        if (usuarioService.existePorEmail(emailSimulado)) {
            this.motoristaId = usuarioService.buscarPorEmail(emailSimulado).id();
            return this.motoristaId;
        }

        Integer idPerfil = perfilService.buscarPorPerfil(UserPerfil.MOTORISTA).id();
        this.motoristaId = usuarioService.criarUsuario(new UsuarioRequestDto(
                "MOTORISTA SIMULADO",
                emailSimulado,
                "12345",
                null,
                idPerfil
        )).id();

        return this.motoristaId;
    }
}