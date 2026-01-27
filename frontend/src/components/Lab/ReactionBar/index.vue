<script setup lang="ts">
import { computed } from 'vue'
import type { ReactionType, ReactionStats, MyReaction } from '@/types/Moment'

/**
 * ReactionBar Component
 *
 * A scholarly-styled emoji reaction bar for moments.
 * Displays reaction buttons with counts and active states.
 */

interface Props {
  stats: ReactionStats
  myReaction: MyReaction | null
  disabled?: boolean
}

interface Emits {
  (e: 'toggle', reactionType: ReactionType): void
}

const props = withDefaults(defineProps<Props>(), {
  disabled: false
})

const emit = defineEmits<Emits>()

// Reaction type configuration with emojis and labels
const reactionTypes: Array<{ type: ReactionType; emoji: string; label: string }> = [
  { type: 'like', emoji: '👍', label: '点赞' },
  { type: 'love', emoji: '❤️', label: '喜欢' },
  { type: 'haha', emoji: '😂', label: '哈哈' },
  { type: 'wow', emoji: '😮', label: '惊讶' },
  { type: 'sad', emoji: '😢', label: '伤心' },
  { type: 'angry', emoji: '😠', label: '生气' }
]

/**
 * Get reaction count for a specific type
 */
const getCount = (type: ReactionType): number => {
  return props.stats?.[type] || 0
}

/**
 * Check if a reaction type is active
 */
const isActive = (type: ReactionType): boolean => {
  return props.myReaction?.reactionType === type
}

/**
 * Handle reaction click
 */
const handleClick = (type: ReactionType) => {
  if (!props.disabled) {
    emit('toggle', type)
  }
}
</script>

<template>
  <div class="reaction-bar">
    <div
      v-for="reaction in reactionTypes"
      :key="reaction.type"
      class="reaction-item"
      :class="{
        active: isActive(reaction.type),
        disabled: disabled
      }"
      :title="reaction.label"
      @click="handleClick(reaction.type)"
    >
      <span class="emoji">{{ reaction.emoji }}</span>
      <span class="count" v-if="getCount(reaction.type) > 0">
        {{ getCount(reaction.type) }}
      </span>
    </div>
  </div>
</template>

<style scoped lang="scss">
/**
 * ReactionBar - Scholarly Elegance Style
 */

.reaction-bar {
  --scholarly-gold: #c9a962;
  --scholarly-gold-soft: rgba(201, 169, 98, 0.15);
  --scholarly-ink: #2c3e50;
  --scholarly-border: rgba(44, 62, 80, 0.08);
  --scholarly-paper: #faf8f5;

  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  padding: 12px 14px;
  background: var(--scholarly-paper);
  border-radius: 12px;
  border: 1px solid var(--scholarly-border);
}

.reaction-item {
  display: flex;
  align-items: center;
  gap: 5px;
  padding: 6px 12px;
  border-radius: 18px;
  background: #fff;
  cursor: pointer;
  transition: all 0.25s ease;
  border: 1px solid var(--scholarly-border);
  user-select: none;

  &:hover:not(.disabled) {
    background: var(--scholarly-gold);
    border-color: var(--scholarly-gold);
    transform: translateY(-2px);
    box-shadow: 0 4px 12px rgba(201, 169, 98, 0.25);

    .count {
      color: #fff;
    }
  }

  &.active {
    background: var(--scholarly-gold);
    border-color: var(--scholarly-gold);
    box-shadow: 0 2px 8px rgba(201, 169, 98, 0.3);

    .count {
      color: #fff;
    }
  }

  &.disabled {
    cursor: not-allowed;
    opacity: 0.6;
  }

  .emoji {
    font-size: 18px;
    line-height: 1;
    transition: transform 0.2s ease;
  }

  &:hover:not(.disabled) .emoji {
    transform: scale(1.15);
  }

  .count {
    font-size: 12px;
    font-weight: 600;
    color: var(--scholarly-ink);
    min-width: 14px;
    text-align: center;
    transition: color 0.25s ease;
  }
}
</style>
