<template>
  <div ref="rootRef" class="xc-video-player">
    <video ref="videoRef" class="xc-video" :src="src" preload="metadata" disablepictureinpicture
      @contextmenu.prevent @click="togglePlay" @timeupdate="onTimeUpdate" @loadedmetadata="onLoadedMeta"
      @play="playing = true" @pause="playing = false" @ended="playing = false"></video>
    <div class="xc-video-bar" @click.stop>
      <span class="xc-video-btn" :title="playing ? '暂停' : '播放'" @click="togglePlay">
        <PauseOutlined v-if="playing" />
        <CaretRightOutlined v-else />
      </span>
      <span class="xc-video-btn" title="快退 10 秒" @click="seekBy(-10)">
        <BackwardOutlined />
      </span>
      <span class="xc-video-btn" title="停止" @click="stop">
        <StopFilled />
      </span>
      <span class="xc-video-btn" title="快进 10 秒" @click="seekBy(10)">
        <ForwardOutlined />
      </span>
      <span class="xc-video-time">{{ formatTime(current) }} / {{ formatTime(duration) }}</span>
      <a-slider class="xc-video-slider" :min="0" :max="duration || 0" :step="0.1" :disabled="!duration"
        :value="current" @change="onSliderChange" @after-change="onSliderAfterChange"
        @pointerdown="dragging = true" />
      <span class="xc-video-btn" :title="muted ? '取消静音' : '静音'" @click="toggleMute">
        <AudioMutedOutlined v-if="muted || volume === 0" />
        <SoundOutlined v-else />
      </span>
      <a-slider class="xc-video-volume" :min="0" :max="1" :step="0.05" :value="volume"
        :tooltip-open="false" @change="onVolumeChange" />
      <span class="xc-video-btn" :title="fullscreen ? '退出全屏' : '全屏'" @click="toggleFullscreen">
        <FullscreenExitOutlined v-if="fullscreen" />
        <FullscreenOutlined v-else />
      </span>
    </div>
  </div>
</template>

<script lang="ts" setup>
/**
 * 视频播放器（共享组件）：自适应容器缩放（object-fit contain，禁止滚动条），
 * 自定义控制条：播放/暂停、快退/快进 10 秒、进度拖拽、当前时间/总时长。
 * 不用浏览器原生 controls，避免右键/下载入口（配合 oncontextmenu 屏蔽）。
 */
import { onBeforeUnmount, onMounted, ref } from 'vue';
import { formatDurationSec as formatTime } from '@/utils/timeFormat';

const emit = defineEmits<{ (e: 'timeupdate', seconds: number): void }>();

defineProps<{ src: string }>();

const rootRef = ref<HTMLElement | null>(null);
const videoRef = ref<HTMLVideoElement | null>(null);
const playing = ref(false);
const current = ref(0);
const duration = ref(0);
/** 拖拽进度条期间暂停 timeupdate 回写，避免滑块与播放进度互相打架 */
const dragging = ref(false);
/** 音量（0~1）与静音状态 */
const volume = ref(1);
const muted = ref(false);
/** 是否处于播放器全屏 */
const fullscreen = ref(false);

const togglePlay = () => {
  const v = videoRef.value;
  if (!v) return;
  if (v.paused) {
    void v.play().catch(() => {
      /* 自动播放被拦截等场景，静默 */
    });
  } else {
    v.pause();
  }
};

const seekBy = (delta: number) => {
  const v = videoRef.value;
  if (!v || !Number.isFinite(v.duration)) return;
  v.currentTime = Math.min(Math.max(0, v.currentTime + delta), v.duration);
  current.value = v.currentTime;
};

const onTimeUpdate = () => {
  if (!dragging.value && videoRef.value) {
    current.value = videoRef.value.currentTime;
    // 供预览弹窗做「识别文字随播放高亮」联动
    emit('timeupdate', current.value);
  }
};

const onLoadedMeta = () => {
  if (videoRef.value && Number.isFinite(videoRef.value.duration)) {
    duration.value = videoRef.value.duration;
  }
};

const onSliderChange = (val: number | [number, number]) => {
  current.value = Array.isArray(val) ? val[0] : val;
};

const onSliderAfterChange = (val: number | [number, number]) => {
  const t = Array.isArray(val) ? val[0] : val;
  dragging.value = false;
  if (videoRef.value && Number.isFinite(t)) {
    videoRef.value.currentTime = t;
    current.value = t;
  }
};

/** 停止：暂停并回到开头 */
const stop = () => {
  const v = videoRef.value;
  if (!v) return;
  v.pause();
  v.currentTime = 0;
  current.value = 0;
};

/** 音量滑条：同步 video 元素，拖到 0 视为静音 */
const onVolumeChange = (val: number | [number, number]) => {
  const t = Array.isArray(val) ? val[0] : val;
  volume.value = t;
  muted.value = t === 0;
  if (videoRef.value) {
    videoRef.value.volume = t;
    videoRef.value.muted = t === 0;
  }
};

/** 静音切换：取消静音时音量为 0 则恢复到 50% */
const toggleMute = () => {
  const v = videoRef.value;
  if (!v) return;
  if (muted.value) {
    muted.value = false;
    v.muted = false;
    if (volume.value === 0) {
      volume.value = 0.5;
      v.volume = 0.5;
    }
  } else {
    muted.value = true;
    v.muted = true;
  }
};

/** 全屏切换：对播放器根元素请求/退出全屏，状态由 fullscreenchange 事件同步 */
const toggleFullscreen = () => {
  const el = rootRef.value;
  if (!el) return;
  if (document.fullscreenElement) {
    void document.exitFullscreen().catch(() => {
      /* 退出失败静默 */
    });
  } else {
    void el.requestFullscreen().catch(() => {
      /* 浏览器拒绝（非用户手势等）静默 */
    });
  }
};
const onFullscreenChange = () => {
  fullscreen.value = document.fullscreenElement === rootRef.value;
};
onMounted(() => document.addEventListener('fullscreenchange', onFullscreenChange));
onBeforeUnmount(() => document.removeEventListener('fullscreenchange', onFullscreenChange));


/** 供预览弹窗的转写时间轴点句跳转（毫秒 → 秒） */
const seek = (ms: number) => {
  const v = videoRef.value;
  if (!v || !Number.isFinite(ms)) return;
  const seconds = Math.max(0, ms / 1000);
  v.currentTime = Number.isFinite(v.duration) ? Math.min(seconds, v.duration) : seconds;
  current.value = v.currentTime;
};
defineExpose({ seek });
</script>

<style scoped>
/* 播放器占满父容器：内部自适应缩放，任何尺寸都不产生滚动条 */
.xc-video-player {
  width: 100%;
  height: 100%;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  background: #000;
}

.xc-video {
  flex: 1;
  min-height: 0;
  width: 100%;
  object-fit: contain;
  cursor: pointer;
}

.xc-video-bar {
  flex: none;
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 6px 14px;
  background: rgba(20, 20, 20, 0.85);
  user-select: none;
}

.xc-video-btn {
  color: #fff;
  font-size: 16px;
  line-height: 1;
  cursor: pointer;
  transition: color 0.2s;
}

.xc-video-btn:hover {
  color: var(--xc-primary);
}

.xc-video-time {
  color: #fff;
  font-size: 12px;
  white-space: nowrap;
  font-variant-numeric: tabular-nums;
}

.xc-video-slider {
  flex: 1;
  margin: 0;
}

/* 音量滑条：固定窄宽度，不参与进度条伸缩 */
.xc-video-volume {
  flex: none;
  width: 88px;
  margin: 0;
}

/* 全屏时控制条保持底部可见（黑底不透明度提高） */
.xc-video-player:fullscreen {
  background: #000;
}

.xc-video-player:fullscreen .xc-video-bar {
  background: rgba(20, 20, 20, 0.92);
}
</style>
