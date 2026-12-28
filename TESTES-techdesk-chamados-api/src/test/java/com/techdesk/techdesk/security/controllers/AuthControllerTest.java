package com.techdesk.techdesk.security.controllers;

import com.techdesk.techdesk.security.config.SecurityConfig;
import com.techdesk.techdesk.security.service.AuthService;
import com.techdesk.techdesk.security.service.TokenService;
import com.techdesk.techdesk.security.service.UserDetailsServiceImpl;
import com.techdesk.techdesk.usuarios.entity.UserRole;
import com.techdesk.techdesk.usuarios.entity.Usuario;
import com.techdesk.techdesk.usuarios.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Usa a autenticação real do Spring Security; só o acesso ao banco é simulado.
@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, AuthService.class, TokenService.class, UserDetailsServiceImpl.class})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private UsuarioRepository usuarioRepository;

    @Test
    @DisplayName("Deve Retornar Token Quando Login For Valido")
    void deveRetornarTokenQuandoLoginForValido() throws Exception {

        when(usuarioRepository.findByLogin("maria")).thenReturn(criarUsuario());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credenciais("maria", "senha-correta")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());

    }

    @Test
    @DisplayName("Deve Retornar 401 Quando Senha Estiver Errada")
    void deveRetornar401QuandoSenhaEstiverErrada() throws Exception {

        when(usuarioRepository.findByLogin("maria")).thenReturn(criarUsuario());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credenciais("maria", "senha-errada")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Login ou senha inválidos."))
                .andExpect(jsonPath("$.token").doesNotExist());

    }

    @Test
    @DisplayName("Deve Retornar 401 Com A Mesma Mensagem Quando Usuario Nao Existir")
    void deveRetornar401QuandoUsuarioNaoExistir() throws Exception {

        when(usuarioRepository.findByLogin("ninguem")).thenReturn(null);

        // Mesma mensagem da senha errada, para não revelar quais logins existem
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credenciais("ninguem", "qualquer")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Login ou senha inválidos."));

    }

    @Test
    @DisplayName("Deve Retornar 409 Ao Registrar Login Ja Cadastrado")
    void deveRetornar409AoRegistrarLoginJaCadastrado() throws Exception {

        when(usuarioRepository.existsByLogin("maria")).thenReturn(true);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credenciais("maria", "outra-senha")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Login já cadastrado: maria"));

        verify(usuarioRepository, never()).save(any());

    }

    private Usuario criarUsuario() {
        return new Usuario("maria", passwordEncoder.encode("senha-correta"), UserRole.USER);
    }

    private String credenciais(String login, String senha) {
        return """
                {"login": "%s", "senha": "%s"}
                """.formatted(login, senha);
    }

}
