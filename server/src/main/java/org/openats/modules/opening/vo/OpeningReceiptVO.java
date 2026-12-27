package org.openats.modules.opening.vo;

import java.util.List;

public record OpeningReceiptVO(Long openingId, List<Long> seatIds, Long version) {}
