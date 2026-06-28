#!/usr/bin/env bash
# Generates all data/asset JSON for the "unfinished anvil" welding chain, for every TFC anvil metal.
# Run from the project root:  bash tools/gen_unfinished_anvils.sh
# This is a build-time authoring helper; it is not shipped in the mod jar.
set -euo pipefail

MODID="tfc_anvil_builder"
RES="src/main/resources"
DATA="$RES/data/$MODID"
ASSETS="$RES/assets/$MODID"
# Overrides written into TFC's own namespace to disable its default crafting-table anvil recipes.
TFCDATA="$RES/data/tfc"

# metal | tier | forging_temp | welding_temp | melt_temp
# tier here is the metal's own tier; the welding/forging recipes use (tier-1) = "use the previous anvil".
METALS=(
  "copper|1|648|864|1080"
  "bronze|2|570|760|950"
  "bismuth_bronze|2|591|788|985"
  "black_bronze|2|642|856|1070"
  "wrought_iron|3|921|1228|1535"
  "steel|4|924|1232|1540"
  "black_steel|5|891|1188|1485"
  "blue_steel|6|924|1232|1540"
  "red_steel|6|924|1232|1540"
)

STAGES=6
# Heat capacity per stage: double_ingot capacity (5.714286) * number of double ingots welded so far.
# stage 1 = 2 ingots ... stage 6 = 7 ingots (=> 40.0, matching the finished anvil).
CAP=("11.428572" "17.142858" "22.857144" "28.571430" "34.285716" "40.0")
# Metal content in mB per stage: 200 mB per double ingot.
MB=(400 600 800 1000 1200 1400)

mkdir -p "$DATA/recipe/welding" "$DATA/recipe/anvil" "$DATA/recipe/heating" \
         "$DATA/tfc/item_heat" "$DATA/tfc/item_size" "$ASSETS/models/item" \
         "$TFCDATA/recipe/crafting/metal/anvil"

# Cube faces with full-texture UV (box stretches the metal texture, matching bids' use of the anvil icon).
FACES='"north":{"uv":[0,0,16,16],"texture":"#all"},"south":{"uv":[0,0,16,16],"texture":"#all"},"east":{"uv":[0,0,16,16],"texture":"#all"},"west":{"uv":[0,0,16,16],"texture":"#all"},"up":{"uv":[0,0,16,16],"texture":"#all"},"down":{"uv":[0,0,16,16],"texture":"#all"}'
DISPLAY='"display":{"gui":{"rotation":[30,225,0],"translation":[0,0,0],"scale":[0.625,0.625,0.625]},"ground":{"rotation":[0,0,0],"translation":[0,3,0],"scale":[0.25,0.25,0.25]},"fixed":{"rotation":[0,0,0],"translation":[0,0,0],"scale":[0.5,0.5,0.5]},"thirdperson_righthand":{"rotation":[75,45,0],"translation":[0,2.5,0],"scale":[0.375,0.375,0.375]},"firstperson_righthand":{"rotation":[0,45,0],"translation":[0,0,0],"scale":[0.4,0.4,0.4]}}'

# Boxes ported from tfcplus-bids RenderUnfinishedAnvil (0-1 coords scaled to 0-16), stacked bottom-up.
B_FEET="{\"name\":\"feet\",\"from\":[3.2,0,0],\"to\":[12.8,1.6,16],\"faces\":{$FACES}}"
B_FEET2="{\"name\":\"feet2\",\"from\":[4,1.6,1.6],\"to\":[12,3.2,14.4],\"faces\":{$FACES}}"
B_CORE1="{\"name\":\"core1\",\"from\":[5.6,3.2,2.4],\"to\":[10.4,4.8,13.6],\"faces\":{$FACES}}"
B_CORE2="{\"name\":\"core2\",\"from\":[5.6,4.8,2.4],\"to\":[10.4,6.4,13.6],\"faces\":{$FACES}}"
B_TOP="{\"name\":\"top\",\"from\":[4.8,6.4,1.6],\"to\":[11.2,8,14.4],\"faces\":{$FACES}}"

# gen_model <metal> <texture>: writes the 6 stage models for one metal.
gen_model() {
  local M="$1" TEX="$2"
  local -a sets=(
    "$B_FEET"
    "$B_FEET,$B_FEET2"
    "$B_FEET,$B_FEET2,$B_CORE1"
    "$B_FEET,$B_FEET2,$B_CORE1,$B_CORE2"
    "$B_FEET,$B_FEET2,$B_CORE1,$B_CORE2,$B_TOP"
    "$B_FEET,$B_FEET2,$B_CORE1,$B_CORE2,$B_TOP"
  )
  local s
  for s in 1 2 3 4 5 6; do
    printf '{\n  "credit": "Boxes ported from tfcplus-bids RenderUnfinishedAnvil, textured with TFC %s anvil texture",\n  "textures": {"particle":"%s","all":"%s"},\n  "elements": [%s],\n  %s\n}\n' \
      "$M" "$TEX" "$TEX" "${sets[$((s-1))]}" "$DISPLAY" \
      > "$ASSETS/models/item/unfinished_anvil_${M}_${s}.json"
  done
}

echo "Generation tables loaded for ${#METALS[@]} metals."

for row in "${METALS[@]}"; do
  IFS='|' read -r M TIER FORGE WELD MELT <<< "$row"
  RTIER=$(( TIER - 1 ))   # use the previous-grade anvil
  [ "$RTIER" -lt 0 ] && RTIER=0
  ITEM="$MODID:unfinished_anvil_${M}"

  # ---- welding recipes: stage 1 (2 double ingots) then stages 2..6 (+1 double ingot each) ----
  cat > "$DATA/recipe/welding/unfinished_anvil_${M}_1.json" <<EOF
{
  "type": "tfc:welding",
  "first_input": { "tag": "c:double_ingots/${M}" },
  "second_input": { "tag": "c:double_ingots/${M}" },
  "tier": ${RTIER},
  "result": { "count": 1, "id": "${ITEM}_1" }
}
EOF
  for s in 2 3 4 5 6; do
    prev=$(( s - 1 ))
    cat > "$DATA/recipe/welding/unfinished_anvil_${M}_${s}.json" <<EOF
{
  "type": "tfc:welding",
  "first_input": { "item": "${ITEM}_${prev}" },
  "second_input": { "tag": "c:double_ingots/${M}" },
  "tier": ${RTIER},
  "result": { "count": 1, "id": "${ITEM}_${s}" }
}
EOF
  done

  # ---- final forging recipe: stage 6 -> finished TFC anvil (last three steps are hits) ----
  cat > "$DATA/recipe/anvil/unfinished_anvil_${M}_finish.json" <<EOF
{
  "type": "tfc:anvil",
  "ingredient": { "item": "${ITEM}_6" },
  "tier": ${RTIER},
  "rules": ["hit_last", "hit_second_last", "hit_third_last"],
  "apply_bonus": false,
  "result": { "count": 1, "id": "tfc:metal/anvil/${M}" }
}
EOF

  # ---- disable TFC's default crafting-table anvil recipe (7 double ingots -> anvil) ----
  # Same resource location as TFC's recipe; this mod loads after TFC so the override wins. The
  # neoforge:never condition makes the recipe fail to load, leaving welding as the only path.
  cat > "$TFCDATA/recipe/crafting/metal/anvil/${M}.json" <<EOF
{
  "neoforge:conditions": [ { "type": "neoforge:never" } ],
  "type": "minecraft:crafting_shaped",
  "category": "misc",
  "key": { "#": { "tag": "c:double_ingots/${M}" } },
  "pattern": ["###", " # ", "###"],
  "result": { "count": 1, "id": "tfc:metal/anvil/${M}" }
}
EOF

  TEX="tfc:block/metal/smooth/${M}"
  for idx in 0 1 2 3 4 5; do
    s=$(( idx + 1 ))
    cap="${CAP[$idx]}"
    mb="${MB[$idx]}"

    # item_heat: gives the stage item forging + welding temperatures (same as the metal)
    cat > "$DATA/tfc/item_heat/unfinished_anvil_${M}_${s}.json" <<EOF
{
  "ingredient": { "item": "${ITEM}_${s}" },
  "heat_capacity": ${cap},
  "forging_temperature": ${FORGE}.0,
  "welding_temperature": ${WELD}.0
}
EOF

    # heating: melts the stage item back into molten metal at the metal's melt point
    cat > "$DATA/recipe/heating/unfinished_anvil_${M}_${s}.json" <<EOF
{
  "type": "tfc:heating",
  "ingredient": { "item": "${ITEM}_${s}" },
  "result_fluid": { "amount": ${mb}, "id": "tfc:metal/${M}" },
  "temperature": ${MELT}.0
}
EOF
  done

  # ---- per-metal item_size: huge / very_heavy, same as a finished anvil, for ALL stages ----
  # Build an ingredient that matches every stage item of this metal.
  items=""
  for s in 1 2 3 4 5 6; do
    [ -n "$items" ] && items="$items, "
    items="$items{ \"item\": \"${ITEM}_${s}\" }"
  done
  cat > "$DATA/tfc/item_size/unfinished_anvil_${M}.json" <<EOF
{
  "ingredient": [ ${items} ],
  "size": "huge",
  "weight": "very_heavy"
}
EOF

  # ---- per-stage box models (ported from tfcplus-bids RenderUnfinishedAnvil, TFC metal texture) ----
  gen_model "$M" "$TEX"

  echo "  generated metal: $M (tier $TIER, recipe tier $RTIER, melt ${MELT}C)"
  # GENMARKER
done
echo "Done."


