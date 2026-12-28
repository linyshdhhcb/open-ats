package org.openats.modules.opening.vo;

import java.util.List;

public record ClosurePreviewVO(String previewDigest, List<String> blockers, List<String> disabledModules,
                               List<DispositionVO> items) {}
