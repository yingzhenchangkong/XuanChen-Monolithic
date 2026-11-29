<template>
  <a-row :gutter="20">
    <a-col :span="5">
      <UserAvatar />
    </a-col>
    <a-col :span="10">
      <UserInfo />
    </a-col>
    <a-col :span="9">
      <ChangePassword />
    </a-col>
  </a-row>
  <a-row :gutter="20" style="margin-top: 20px;">
    <a-col :span="24">
      <HelpCenter />
    </a-col>
  </a-row>
</template>
<script setup lang="ts">
import HelpCenter from './components/HelpCenter.vue';
import ChangePassword from './components/ChangePassword.vue';
import UserAvatar from './components/UserAvatar.vue';
import UserInfo from './components/UserInfo.vue';
</script>