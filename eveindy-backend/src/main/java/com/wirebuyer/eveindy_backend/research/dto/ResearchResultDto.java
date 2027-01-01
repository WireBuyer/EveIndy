package com.wirebuyer.eveindy_backend.research.dto;

import com.wirebuyer.eveindy_backend.fees.JobFees;

public record ResearchResultDto(String meTime, JobFees meFees, String teTime, JobFees teFees) {}
