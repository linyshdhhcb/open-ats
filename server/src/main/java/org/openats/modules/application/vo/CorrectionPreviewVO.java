package org.openats.modules.application.vo;

import java.util.List;
import org.openats.modules.application.api.CorrectionWork.Impact;

public record CorrectionPreviewVO(String previewDigest, List<String> blockers, List<Impact> impacts,
                                  List<CorrectionMetricVO> metrics, String correctionReason, String evidenceRef) {}
