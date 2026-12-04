package com.fenglin.springboottest.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fenglin.springboottest.entity.AuctionListing;
import org.apache.ibatis.annotations.Mapper;

/** 万宝阁拍品 Mapper */
@Mapper
public interface AuctionListingMapper extends BaseMapper<AuctionListing> {
}
