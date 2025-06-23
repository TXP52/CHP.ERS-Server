package com.chp.chpers.service.approval;

public interface ApproverResolver {
    ApprovalAssignment resolve(Object payloadDto);
    String getStrategyName();
}