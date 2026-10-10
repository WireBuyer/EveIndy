package com.wirebuyer.eveindy_backend.bom;

import com.wirebuyer.eveindy_backend.bom.inv.InvRepository;
import com.wirebuyer.eveindy_backend.bom.inv.InvType;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class BomService {

    private final InvRepository invRepository;

    public BomService(InvRepository invRepository) {
        this.invRepository = invRepository;
    }


    public void getData(List<String> choices) {
        List<InvType> res = invRepository.findByTypeNameIn(choices);

        for (InvType invType : res) {
            System.out.println(invType);
        }


    }
}
