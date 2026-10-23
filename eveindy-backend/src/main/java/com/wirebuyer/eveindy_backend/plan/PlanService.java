package com.wirebuyer.eveindy_backend.plan;

import com.wirebuyer.eveindy_backend.plan.entity.PlanEntity;
import com.wirebuyer.eveindy_backend.security.repo.EveUserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
// sets the default transaction behavior to read only
@Transactional(readOnly = true)
public class PlanService {

    private final PlanRepository planRepository;
    private final EveUserRepository eveUserRepository;

    public PlanService(PlanRepository planRepository, EveUserRepository eveUserRepository) {
        this.planRepository = planRepository;
        this.eveUserRepository = eveUserRepository;
    }

    // follows the default transaction behavior
    public List<PlanEntity> list(long userId) {
        return planRepository.findAllByUser_IdOrderByNameAsc(userId);
    }

    // overrides the default and allows writes
    @Transactional
    public PlanEntity create(long userId, String name, String description) {
        PlanEntity plan = new PlanEntity(eveUserRepository.getReferenceById(userId), name.strip(), description);
        return planRepository.save(plan);
    }

    @Transactional
    public PlanEntity update(long userId, UUID id, String name, String description) {
        PlanEntity plan = findOwnedPlan(userId, id);
        plan.setName(name.strip());
        plan.setDescription(description);
        return planRepository.save(plan);
    }

    @Transactional
    public void delete(long userId, UUID id) {
        planRepository.delete(findOwnedPlan(userId, id));
    }

    private PlanEntity findOwnedPlan(long userId, UUID id) {
        return planRepository.findByIdAndUser_Id(id, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Plan not found"));
    }

}
