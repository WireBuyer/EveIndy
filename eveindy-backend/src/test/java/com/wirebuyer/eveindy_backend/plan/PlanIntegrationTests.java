package com.wirebuyer.eveindy_backend.plan;

import com.wirebuyer.eveindy_backend.EveindyBackendApplication;
import com.wirebuyer.eveindy_backend.bom.domain.BomNode;
import com.wirebuyer.eveindy_backend.bom.domain.BomResult;
import com.wirebuyer.eveindy_backend.bom.BomService;
import com.wirebuyer.eveindy_backend.market.MarketHub;
import com.wirebuyer.eveindy_backend.market.MarketPrice;
import com.wirebuyer.eveindy_backend.market.MarketPrices;
import com.wirebuyer.eveindy_backend.market.PriceSource;
import com.wirebuyer.eveindy_backend.plan.dto.UpdatePlanDefaultsRequest;
import com.wirebuyer.eveindy_backend.plan.dto.UpdatePrintOverridesRequest;
import com.wirebuyer.eveindy_backend.plan.entity.PlanEntity;
import com.wirebuyer.eveindy_backend.plan.repo.PlanRepository;
import com.wirebuyer.eveindy_backend.pricing.PricingProfileService;
import com.wirebuyer.eveindy_backend.pricing.PricingSettings;
import com.wirebuyer.eveindy_backend.pricing.dto.SavePricingProfileRequest;
import com.wirebuyer.eveindy_backend.security.EveOAuth2User;
import com.wirebuyer.eveindy_backend.security.EveUserService;
import com.wirebuyer.eveindy_backend.security.entity.EveUser;
import com.wirebuyer.eveindy_backend.security.repo.EveUserRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.OAuth2LoginRequestPostProcessor;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.web.client.RestTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oauth2Login;
import static org.springframework.test.web.client.ExpectedCount.twice;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// TODO: break this up into smaller test classes

@Testcontainers
@SpringBootTest(classes = EveindyBackendApplication.class, properties = {
        "debug=false",
        "spring.main.banner-mode=off",
        "logging.level.org.springframework=ERROR",
        "logging.level.org.hibernate=ERROR",
        "spring.jpa.open-in-view=false"
})
@ActiveProfiles("test")
@AutoConfigureMockMvc
class PlanIntegrationTests {

    private static final long USER_ID = 123456789L;
    private static final long OTHER_USER_ID = 987654321L;
    private static final int VEXOR_BLUEPRINT = 971;
    private static final int RAVEN_BLUEPRINT = 688;

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.6");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    MockMvc mvc;
    @Autowired
    PlanService service;
    @Autowired
    RootPrintService rootPrintService;
    @Autowired
    PrintSettingsService printSettingsService;
    @Autowired
    BomService bomService;
    @Autowired
    PlanRepository plans;
    @Autowired
    EveUserRepository users;
    @Autowired
    EveUserService eveUsers;
    @Autowired
    PricingProfileService pricingProfileService;
    @Autowired
    MarketPrices marketPrices;

    @BeforeEach
    void clearIsolatedDatabase() {
        plans.deleteAllInBatch();
        users.deleteAllInBatch();
        // market prices count as loaded, with no orders for any item
        marketPrices.replace(Map.of(MarketHub.JITA, Map.of()));
    }

    @Test
    void listsOnlyOwnedPlans() throws Exception {
        service.createPlan(owner(OTHER_USER_ID).getId(), "Someone else's plan", null);
        PlanEntity ownPlan = createPlan("My plan", null);

        mvc.perform(get("/api/plans").with(user()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(ownPlan.getId().toString()));
    }

    @Test
    void createsPlanFromFormParametersAndReturnsSummary() throws Exception {
        mvc.perform(post("/api/plans").with(user()).with(csrfHeader())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("name", "  Production  ")
                        .param("description", "Ship builds"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.name").value("Production"))
                .andExpect(jsonPath("$.description").value("Ship builds"))
                .andExpect(jsonPath("$.*", hasSize(3)));

        assertThat(plans.findAll()).singleElement().satisfies(plan -> {
            assertThat(plan.getName()).isEqualTo("Production");
            assertThat(plan.getDescription()).isEqualTo("Ship builds");
            assertThat(plan.getUser().getId()).isEqualTo(owner(USER_ID).getId());
        });
    }

    @Test
    void patchesOnlySuppliedMetadataAndAllowsClearingDescription() throws Exception {
        PlanEntity plan = createPlan("Original", "Before");
        rootPrintService.addRootPrint(owner(USER_ID).getId(), plan.getId(), VEXOR_BLUEPRINT);

        mvc.perform(patch("/api/plans/{planId}", plan.getId()).with(user()).with(csrfHeader())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .content("name=Renamed+plan&description=Updated"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(plan.getId().toString()))
                .andExpect(jsonPath("$.name").value("Renamed plan"))
                .andExpect(jsonPath("$.description").value("Updated"))
                .andExpect(jsonPath("$.*", hasSize(3)));
        PlanEntity updated = plans.findById(plan.getId()).orElseThrow();
        assertThat(updated.getName()).isEqualTo("Renamed plan");
        assertThat(updated.getDescription()).isEqualTo("Updated");

        mvc.perform(patch("/api/plans/{planId}", plan.getId()).with(user()).with(csrfHeader())
                        .queryParam("name", "  Name only  "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Name only"))
                .andExpect(jsonPath("$.description").value("Updated"));
        PlanEntity renamed = plans.findById(plan.getId()).orElseThrow();
        assertThat(renamed.getName()).isEqualTo("Name only");
        assertThat(renamed.getDescription()).isEqualTo("Updated");

        mvc.perform(patch("/api/plans/{planId}", plan.getId()).with(user()).with(csrfHeader())
                        .queryParam("description", "Description only"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Name only"))
                .andExpect(jsonPath("$.description").value("Description only"));
        PlanEntity described = plans.findById(plan.getId()).orElseThrow();
        assertThat(described.getName()).isEqualTo("Name only");
        assertThat(described.getDescription()).isEqualTo("Description only");

        mvc.perform(patch("/api/plans/{planId}", plan.getId()).with(user()).with(csrfHeader())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .content("description="))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Name only"));
        PlanEntity cleared = plans.findById(plan.getId()).orElseThrow();
        assertThat(cleared.getName()).isEqualTo("Name only");
        assertThat(cleared.getDescription()).isNull();

        mvc.perform(post("/api/plans").with(user()).with(csrfHeader())
                        .queryParam("name", "Another plan"))
                .andExpect(status().isCreated());
    }

    @Test
    void rejectsInvalidMetadataParametersWithoutChangingPlans() throws Exception {
        PlanEntity plan = createPlan("Keep", "Original description");

        mvc.perform(post("/api/plans").with(user()).with(csrfHeader()))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/plans/{planId}", plan.getId()).with(user()).with(csrfHeader()))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/plans/{planId}", plan.getId()).with(user()).with(csrfHeader())
                        .param("name", "").param("description", ""))
                .andExpect(status().isBadRequest());
        for (String invalidName : List.of("", "   ", "x".repeat(76))) {
            mvc.perform(post("/api/plans").with(user()).with(csrfHeader())
                            .param("name", invalidName))
                    .andExpect(status().isBadRequest());
            mvc.perform(patch("/api/plans/{planId}", plan.getId()).with(user()).with(csrfHeader())
                            .param("name", invalidName))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(post("/api/plans").with(user()).with(csrfHeader())
                        .param("name", "Valid").param("description", "x".repeat(101)))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/plans/{planId}", plan.getId()).with(user()).with(csrfHeader())
                        .param("name", "Valid").param("description", "x".repeat(101)))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/plans/{planId}", plan.getId()).with(user()).with(csrfHeader())
                        .param("description", "x".repeat(101)))
                .andExpect(status().isBadRequest());

        assertThat(plans.count()).isEqualTo(1);
        PlanEntity unchanged = plans.findById(plan.getId()).orElseThrow();
        assertThat(unchanged.getName()).isEqualTo("Keep");
        assertThat(unchanged.getDescription()).isEqualTo("Original description");
    }

    @Test
    void calculatesBomFromPersistedRootsAndTheirSettings() {
        PlanEntity plan = createPlan("Production", null);
        long userId = owner(USER_ID).getId();
        var vexor = rootPrintService.addRootPrint(userId, plan.getId(), VEXOR_BLUEPRINT);
        var raven = rootPrintService.addRootPrint(userId, plan.getId(), RAVEN_BLUEPRINT);
        printSettingsService.updatePrintSettings(userId, plan.getId(), new UpdatePrintOverridesRequest(
                List.of(new UpdatePrintOverridesRequest.RootUpdate(vexor.blueprintID(), 10, 20, 2, 3, null)),
                List.of()));

        BomResult result = bomService.calculateBom(userId, plan.getId());

        assertThat(result.builds().get(0)).hasSize(2);
        BomNode vexorBuild = result.builds().get(0).stream()
                .filter(node -> node.metadata().blueprintID() == vexor.blueprintID())
                .findFirst().orElseThrow();
        assertThat(vexorBuild.me()).isEqualTo(10);
        assertThat(vexorBuild.te()).isEqualTo(20);
        assertThat(vexorBuild.runs()).isEqualTo(3);
        assertThat(vexorBuild.prints()).isEqualTo(2);
        assertThat(vexorBuild.requiredQuantity()).isEqualTo(6);
        assertThat(vexorBuild.producedQuantity()).isEqualTo(6);
        assertThat(result.builds().get(0))
                .anySatisfy(node -> {
                    assertThat(node.metadata().blueprintID()).isEqualTo(raven.blueprintID());
                    assertThat(node.requiredQuantity()).isEqualTo(1);
                });
        assertThat(result.shoppingList()).isNotEmpty();
    }

    @Test
    void pricesShoppingListAtPurchaseSourceAndRootsAtSaleSource() {
        PlanEntity plan = createPlan("Priced", null);
        long userId = owner(USER_ID).getId();
        rootPrintService.addRootPrint(userId, plan.getId(), VEXOR_BLUEPRINT);

        BomResult unpriced = bomService.calculateBom(userId, plan.getId());
        int productID = unpriced.builds().get(0).getFirst().metadata().productID();
        int pricedMaterialID = unpriced.shoppingList().get(0).materialTypeID();
        int unpricedMaterialID = unpriced.shoppingList().get(1).materialTypeID();
        MarketPrice productPrice = new MarketPrice(100.0, 120.0);
        MarketPrice materialPrice = new MarketPrice(4.0, 5.0);
        PricingSettings defaults = PricingSettings.DEFAULT;
        marketPrices.replace(Map.of(defaults.hub(), Map.of(
                productID, productPrice,
                pricedMaterialID, materialPrice)));

        // no profile: priced with PricingSettings.DEFAULT
        BomResult defaultPriced = bomService.calculateBom(userId, plan.getId());
        assertThat(defaultPriced.prices())
                .containsEntry(productID, productPrice.get(defaults.saleSource()))
                .containsEntry(pricedMaterialID, materialPrice.get(defaults.purchaseSource()))
                .containsEntry(unpricedMaterialID, null)
                .hasSize(unpriced.shoppingList().size() + 1);

        var profile = pricingProfileService.createPricingProfile(userId,
                new SavePricingProfileRequest("Profile", defaults.hub(), PriceSource.BUY, PriceSource.SPLIT));
        service.updateDefaults(userId, plan.getId(), new UpdatePlanDefaultsRequest(null, null, profile.id()));

        // profile: buys at buy, sells at split, so both differ from the default and from each other
        BomResult profilePriced = bomService.calculateBom(userId, plan.getId());
        assertThat(profilePriced.prices())
                .containsEntry(productID, 110.0)
                .containsEntry(pricedMaterialID, 4.0)
                .containsEntry(unpricedMaterialID, null);
    }

    @Test
    void calculatesEmptyBomForPlanWithoutRoots() {
        PlanEntity plan = createPlan("Empty", null);

        BomResult result = bomService.calculateBom(owner(USER_ID).getId(), plan.getId());

        assertThat(result.builds()).isEmpty();
        assertThat(result.shoppingList()).isEmpty();
    }

    @Test
    void requiresAuthenticationForEveryEndpoint() throws Exception {
        mvc.perform(get("/api/plans")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/calculate").param("planId", UUID.randomUUID().toString()))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/calculate").param("planId", "invalid-id"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/plans").with(csrfHeader()))
                .andExpect(status().isUnauthorized());
        mvc.perform(patch("/api/plans/{id}", UUID.randomUUID()).with(csrfHeader()))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/plans/{id}", UUID.randomUUID()).with(csrfHeader()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void requiresValidCsrfTokensForWrites() throws Exception {
        PlanEntity existing = createPlan("Keep", null);
        mvc.perform(post("/api/plans").with(user()))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/plans/{id}", existing.getId()).with(user()))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/plans/{id}", existing.getId()).with(user()))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/plans/{id}", existing.getId()).with(user())
                        .cookie(new Cookie("XSRF-TOKEN", "expected-token"))
                        .header("X-XSRF-TOKEN", "invalid-token"))
                .andExpect(status().isForbidden());
        assertThat(plans.findById(existing.getId()).orElseThrow().getName()).isEqualTo("Keep");
    }

    @Test
    void databaseEnforcesForeignKeyAndUniqueConstraint() {
        EveUser owner = owner(USER_ID);
        plans.saveAndFlush(new PlanEntity(owner, "Unique", null));
        service.createPlan(owner.getId(), "unique", null);
        service.createPlan(owner(OTHER_USER_ID).getId(), "Unique", null);
        assertThatThrownBy(() -> plans.saveAndFlush(
                new PlanEntity(owner, "Unique", null)))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> plans.saveAndFlush(
                new PlanEntity(users.getReferenceById(Long.MAX_VALUE), "Missing user", null)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void oauthLoginIdempotentlyPersistsTheCharacterId() {
        RestTemplate rest = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(rest).build();
        server.expect(twice(), requestTo("https://login.eveonline.com/v2/oauth/verify"))
                .andRespond(withSuccess("{\"CharacterID\":123456789,\"CharacterName\":\"Test pilot\",\"CharacterOwnerHash\":\"test-owner-123456789\"}",
                        MediaType.APPLICATION_JSON));
        eveUsers.setRestOperations(rest);
        ClientRegistration registration = ClientRegistration.withRegistrationId("eveonline")
                .clientId("test-client").clientSecret("test-secret")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .authorizationUri("https://login.eveonline.com/v2/oauth/authorize")
                .tokenUri("https://login.eveonline.com/v2/oauth/token")
                .redirectUri("https://eveindy.localhost/api/login/oauth2/code/eveonline")
                .userInfoUri("https://login.eveonline.com/v2/oauth/verify")
                .userNameAttributeName("CharacterID").build();
        OAuth2UserRequest request = new OAuth2UserRequest(registration,
                new OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER, "test-token",
                        Instant.now(), Instant.now().plusSeconds(60)));
        EveOAuth2User first = eveUsers.loadUser(request);
        assertThat(first.getName()).isEqualTo(Long.toString(USER_ID));
        assertThat(eveUsers.loadUser(request).getDbId()).isEqualTo(first.getDbId());
        assertThat(users.findById(first.getDbId())).isPresent();
        assertThat(users.count()).isEqualTo(1);
        server.verify();
    }

    private OAuth2LoginRequestPostProcessor user() {
        var oauthUser = new DefaultOAuth2User(
                List.of(new SimpleGrantedAuthority("ROLE_USER")),
                Map.of("CharacterID", USER_ID), "CharacterID");
        return oauth2Login().oauth2User(new EveOAuth2User(oauthUser, owner(USER_ID).getId()));
    }

    private EveUser owner(long eveId) {
        String hash = "test-owner-" + eveId;
        return users.findByEveIdAndCharacterOwnerHash(eveId, hash)
                .orElseGet(() -> users.save(new EveUser(eveId, hash, "Test pilot")));
    }

    private PlanEntity createPlan(String name, String description) {
        return service.createPlan(owner(USER_ID).getId(), name, description);
    }

    private RequestPostProcessor csrfHeader() {
        return request -> {
            String token = UUID.randomUUID().toString();
            request.setCookies(new Cookie("XSRF-TOKEN", token));
            request.addHeader("X-XSRF-TOKEN", token);
            return request;
        };
    }

}
