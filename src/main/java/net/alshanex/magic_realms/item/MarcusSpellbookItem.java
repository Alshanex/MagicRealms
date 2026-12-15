package net.alshanex.magic_realms.item;

import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.api.registry.SpellDataRegistryHolder;
import io.redspace.ironsspellbooks.item.UniqueSpellBook;
import io.redspace.ironsspellbooks.item.weapons.AttributeContainer;
import net.alshanex.magic_realms.data.ChimeraBlueprint;
import net.alshanex.magic_realms.registry.MRDataComponentRegistry;
import net.alshanex.magic_realms.registry.MRSpellRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.NotNull;

import java.util.List;

import static net.alshanex.magic_realms.setup.KeyMappings.OPEN_ASSEMBLY;

/**
 * Marcus's Blood & Ice Hybrid Spellbook (Codex of Frozen Blood).
 * - 10 spell slots total (2 locked: Blood Transfusion + Summon Chimera, and 8 free slots)
 * - Grants +15% Blood Spell Power, +15% Ice Spell Power, and +200 Max Mana
 * - Stores the Chimera assembly blueprint for the Summon Chimera spell
 */
public class MarcusSpellbookItem extends UniqueSpellBook {

    public MarcusSpellbookItem() {
        super(
                SpellDataRegistryHolder.of(
                        new SpellDataRegistryHolder(MRSpellRegistry.BLOOD_TRANSFUSION, 3),
                        new SpellDataRegistryHolder(MRSpellRegistry.SUMMON_CHIMERA, 1)
                ),
                8,
                new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC)
        );
        withSpellbookAttributes(
                new AttributeContainer(AttributeRegistry.BLOOD_SPELL_POWER, 0.15, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                new AttributeContainer(AttributeRegistry.ICE_SPELL_POWER, 0.15, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                new AttributeContainer(AttributeRegistry.MAX_MANA, 200, AttributeModifier.Operation.ADD_VALUE)
        );
    }

    @Override
    public List<Component> getPages(ItemStack stack) {
        if (Boolean.TRUE.equals(stack.get(MRDataComponentRegistry.ALTAR_STORY_BOOK.get()))) {
            List<Component> result = new java.util.ArrayList<>();
            Component title = Component.translatable("story.magic_realms.marcus_thorpan.chapter_6.title")
                    .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD, ChatFormatting.UNDERLINE);

            String[] rawSections = {
                    Component.translatable("story.magic_realms.marcus_thorpan.chapter_6.page_0.text").getString(),
                    Component.translatable("story.magic_realms.marcus_thorpan.chapter_6.page_1.text").getString(),
                    Component.translatable("story.magic_realms.marcus_thorpan.chapter_6.page_2.text").getString()
            };

            for (int s = 0; s < rawSections.length; s++) {
                int firstLimit = (s == 0) ? 210 : 250;
                List<String> chunks = splitIntoPageChunks(rawSections[s], firstLimit, 250);
                for (int c = 0; c < chunks.size(); c++) {
                    Component body = Component.literal(chunks.get(c)).withStyle(ChatFormatting.BLACK);
                    if (s == 0 && c == 0) {
                        result.add(Component.literal("").append(title).append("\n\n").append(body));
                    } else {
                        result.add(body);
                    }
                }
            }
            return result;
        }
        return super.getPages(stack);
    }

    private static List<String> splitIntoPageChunks(String text, int firstLimit, int nextLimit) {
        List<String> chunks = new java.util.ArrayList<>();
        String remaining = text.trim();
        int limit = firstLimit;
        while (!remaining.isEmpty()) {
            if (remaining.length() <= limit) {
                chunks.add(remaining);
                break;
            }
            int cut = -1;
            int dotSpace = remaining.lastIndexOf(". ", limit - 1);
            int dotNl = remaining.lastIndexOf(".\n", limit - 1);
            int dotCut = Math.max(dotSpace, dotNl);
            if (dotCut >= limit / 3) {
                cut = dotCut + 1; // include the period at the end of the page
            } else {
                int spaceCut = remaining.lastIndexOf(' ', limit);
                int nlCut = remaining.lastIndexOf('\n', limit);
                cut = Math.max(spaceCut, nlCut);
                if (cut <= 0) cut = limit;
            }
            chunks.add(remaining.substring(0, cut).trim());
            remaining = remaining.substring(cut).trim();
            limit = nextLimit;
        }
        return chunks;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, Item.TooltipContext context,
                                @NotNull List<Component> tooltipComponents, @NotNull TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltipComponents, flag);

        tooltipComponents.add(Component.empty());
        ChimeraBlueprint blueprint = stack.get(MRDataComponentRegistry.CHIMERA_BLUEPRINT.get());
        if (blueprint != null && blueprint.isComplete()) {
            tooltipComponents.add(
                    Component.translatable("item.magic_realms.catalyst.tooltip.configured")
                            .withStyle(ChatFormatting.GREEN)
            );
            blueprint.customName().ifPresent(name -> {
                if (!name.isBlank()) {
                    tooltipComponents.add(
                            Component.literal("  Name: ")
                                    .withStyle(ChatFormatting.GRAY)
                                    .append(Component.literal(name).withStyle(ChatFormatting.AQUA))
                    );
                }
            });
            blueprint.assembly().ifPresent(assembly -> {
                assembly.getAllAssignments().forEach((slot, entityId) -> {
                    tooltipComponents.add(
                            Component.literal("  " + slot.getSerializedName() + ": ")
                                    .withStyle(ChatFormatting.GRAY)
                                    .append(Component.literal(entityId.toString()).withStyle(ChatFormatting.WHITE))
                    );
                });
            });
        } else {
            tooltipComponents.add(
                    Component.translatable("item.magic_realms.catalyst.tooltip.empty")
                            .withStyle(ChatFormatting.GRAY)
            );
            tooltipComponents.add(
                    Component.translatable("item.magic_realms.catalyst.tooltip.keybind_hint", OPEN_ASSEMBLY.getKey().getDisplayName())
                            .withStyle(ChatFormatting.DARK_GRAY)
            );
        }
    }
}
