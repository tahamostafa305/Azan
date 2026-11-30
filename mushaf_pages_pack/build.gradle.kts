plugins {
  id("com.android.asset-pack")
}

assetPack {
  packName = "mushaf_pages_pack"
  dynamicDelivery {
    deliveryType = "fast-follow"
  }
}
