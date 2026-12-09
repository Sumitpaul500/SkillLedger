import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { useSelector } from 'react-redux';
import api from '../services/api';
import { Sparkles, Plus, Trash2, BookOpen, Award, ArrowRight, CheckCircle2 } from 'lucide-react';

export default function Onboarding() {
  const navigate = useNavigate();
  const { user } = useSelector((state) => state.auth);

  const [categories, setCategories] = useState([]);
  const [skills, setSkills] = useState([]);
  const [teachSkills, setTeachSkills] = useState([]);
  const [learnSkills, setLearnSkills] = useState([]);

  // Form states for adding a teach skill
  const [selectedTeachSkillId, setSelectedTeachSkillId] = useState('');
  const [teachLevel, setTeachLevel] = useState('ADVANCED');

  // Form states for adding a learn skill
  const [selectedLearnSkillId, setSelectedLearnSkillId] = useState('');
  const [learnLevel, setLearnLevel] = useState('BEGINNER');

  const [saving, setSaving] = useState(false);

  useEffect(() => {
    fetchMetadata();
  }, []);

  const fetchMetadata = async () => {
    try {
      const [catRes, skillRes] = await Promise.all([
        api.get('/categories'),
        api.get('/skills')
      ]);
      setCategories(catRes.data.data || []);
      const allS = skillRes.data.data || [];
      setSkills(allS);
      if (allS.length > 0) {
        setSelectedTeachSkillId(allS[0].id);
        setSelectedLearnSkillId(allS.length > 1 ? allS[1].id : allS[0].id);
      }
    } catch (err) {
      console.error('Failed to load metadata:', err);
    }
  };

  const handleAddTeachSkill = () => {
    const s = skills.find(x => x.id === selectedTeachSkillId);
    if (!s) return;
    if (teachSkills.some(x => x.skillId === s.id)) return;
    setTeachSkills([...teachSkills, { skillId: s.id, name: s.name, category: s.category?.name, level: teachLevel }]);
  };

  const handleRemoveTeachSkill = (skillId) => {
    setTeachSkills(teachSkills.filter(x => x.skillId !== skillId));
  };

  const handleAddLearnSkill = () => {
    const s = skills.find(x => x.id === selectedLearnSkillId);
    if (!s) return;
    if (learnSkills.some(x => x.skillId === s.id)) return;
    setLearnSkills([...learnSkills, { skillId: s.id, name: s.name, category: s.category?.name, level: learnLevel }]);
  };

  const handleRemoveLearnSkill = (skillId) => {
    setLearnSkills(learnSkills.filter(x => x.skillId !== skillId));
  };

  const handleCompleteOnboarding = async () => {
    setSaving(true);
    try {
      const finalTeach = teachSkills.length > 0
        ? teachSkills
        : (selectedTeachSkillId ? [{ skillId: selectedTeachSkillId, level: teachLevel }] : []);

      const finalLearn = learnSkills.length > 0
        ? learnSkills
        : (selectedLearnSkillId ? [{ skillId: selectedLearnSkillId, level: learnLevel }] : []);

      // Save all teach skills
      for (const s of finalTeach) {
        await api.post('/profiles/me/skills', {
          skillId: s.skillId,
          skillType: 'TEACH',
          proficiencyLevel: s.level
        });
      }
      // Save all learn skills
      for (const s of finalLearn) {
        await api.post('/profiles/me/skills', {
          skillId: s.skillId,
          skillType: 'LEARN',
          proficiencyLevel: s.level
        });
      }
      navigate('/profile');
    } catch (err) {
      console.error('Failed to save onboarding skills:', err);
      navigate('/explore');
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="max-w-4xl mx-auto px-4 py-12 space-y-8">
      {/* Header */}
      <div className="theme-card p-8 rounded-3xl text-center space-y-3 relative overflow-hidden">
        <div className="w-14 h-14 rounded-2xl bg-indigo-600 text-white flex items-center justify-center mx-auto shadow-lg">
          <Sparkles className="w-7 h-7" />
        </div>
        <h1 className="text-3xl font-extrabold text-slate-900 dark:text-slate-100 tracking-tight">
          Welcome to SkillLedger, {user?.fullName || 'Learner'}!
        </h1>
        <p className="text-sm text-slate-600 dark:text-slate-400 max-w-xl mx-auto">
          Set up your skill profile. Tell us what knowledge you can share as a mentor and what skills you want to learn.
        </p>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        {/* Teach Skills */}
        <div className="theme-card p-6 rounded-2xl space-y-4">
          <div className="flex items-center gap-2 border-b border-slate-200 dark:border-slate-800 pb-3">
            <Award className="w-5 h-5 text-indigo-600 dark:text-indigo-400" />
            <h2 className="font-bold text-base text-slate-900 dark:text-slate-100">Skills You Can Teach</h2>
          </div>

          <div className="space-y-3">
            <div className="space-y-2">
              <label className="block text-xs font-semibold text-slate-600 dark:text-slate-400">Select Skill</label>
              <select
                value={selectedTeachSkillId}
                onChange={(e) => setSelectedTeachSkillId(e.target.value)}
                className="w-full px-3 py-2 rounded-xl theme-input text-xs focus:outline-none"
              >
                {skills.map((s) => (
                  <option key={s.id} value={s.id}>
                    {s.name} ({s.category?.name})
                  </option>
                ))}
              </select>
            </div>

            <div className="space-y-2">
              <label className="block text-xs font-semibold text-slate-600 dark:text-slate-400">Proficiency Level</label>
              <select
                value={teachLevel}
                onChange={(e) => setTeachLevel(e.target.value)}
                className="w-full px-3 py-2 rounded-xl theme-input text-xs focus:outline-none"
              >
                <option value="EXPERT">Expert</option>
                <option value="ADVANCED">Advanced</option>
                <option value="INTERMEDIATE">Intermediate</option>
                <option value="BEGINNER">Beginner</option>
              </select>
            </div>

            <button
              onClick={handleAddTeachSkill}
              className="w-full py-2 px-3 rounded-xl bg-indigo-50 dark:bg-indigo-950/40 text-indigo-700 dark:text-indigo-300 hover:bg-indigo-100 font-semibold text-xs transition-colors flex items-center justify-center gap-1 border border-indigo-200 dark:border-indigo-800"
            >
              <Plus className="w-4 h-4" /> Add Teaching Skill
            </button>
          </div>

          {/* List */}
          <div className="space-y-2 pt-2">
            {teachSkills.map((ts) => (
              <div key={ts.skillId} className="flex items-center justify-between p-2.5 rounded-xl bg-slate-50 dark:bg-slate-800/60 border border-slate-200 dark:border-slate-700">
                <div>
                  <span className="font-semibold text-xs text-slate-800 dark:text-slate-200 block">{ts.name}</span>
                  <span className="text-[10px] text-indigo-600 dark:text-indigo-400 font-mono font-bold">{ts.level}</span>
                </div>
                <button onClick={() => handleRemoveTeachSkill(ts.skillId)} className="text-slate-400 hover:text-red-500 p-1">
                  <Trash2 className="w-4 h-4" />
                </button>
              </div>
            ))}
          </div>
        </div>

        {/* Learn Skills */}
        <div className="theme-card p-6 rounded-2xl space-y-4">
          <div className="flex items-center gap-2 border-b border-slate-200 dark:border-slate-800 pb-3">
            <BookOpen className="w-5 h-5 text-purple-600 dark:text-purple-400" />
            <h2 className="font-bold text-base text-slate-900 dark:text-slate-100">Skills You Want to Learn</h2>
          </div>

          <div className="space-y-3">
            <div className="space-y-2">
              <label className="block text-xs font-semibold text-slate-600 dark:text-slate-400">Select Skill</label>
              <select
                value={selectedLearnSkillId}
                onChange={(e) => setSelectedLearnSkillId(e.target.value)}
                className="w-full px-3 py-2 rounded-xl theme-input text-xs focus:outline-none"
              >
                {skills.map((s) => (
                  <option key={s.id} value={s.id}>
                    {s.name} ({s.category?.name})
                  </option>
                ))}
              </select>
            </div>

            <div className="space-y-2">
              <label className="block text-xs font-semibold text-slate-600 dark:text-slate-400">Current Level</label>
              <select
                value={learnLevel}
                onChange={(e) => setLearnLevel(e.target.value)}
                className="w-full px-3 py-2 rounded-xl theme-input text-xs focus:outline-none"
              >
                <option value="BEGINNER">Beginner</option>
                <option value="INTERMEDIATE">Intermediate</option>
                <option value="ADVANCED">Advanced</option>
              </select>
            </div>

            <button
              onClick={handleAddLearnSkill}
              className="w-full py-2 px-3 rounded-xl bg-purple-50 dark:bg-purple-950/40 text-purple-700 dark:text-purple-300 hover:bg-purple-100 font-semibold text-xs transition-colors flex items-center justify-center gap-1 border border-purple-200 dark:border-purple-800"
            >
              <Plus className="w-4 h-4" /> Add Learning Goal
            </button>
          </div>

          {/* List */}
          <div className="space-y-2 pt-2">
            {learnSkills.map((ls) => (
              <div key={ls.skillId} className="flex items-center justify-between p-2.5 rounded-xl bg-slate-50 dark:bg-slate-800/60 border border-slate-200 dark:border-slate-700">
                <div>
                  <span className="font-semibold text-xs text-slate-800 dark:text-slate-200 block">{ls.name}</span>
                  <span className="text-[10px] text-purple-600 dark:text-purple-400 font-mono font-bold">{ls.level}</span>
                </div>
                <button onClick={() => handleRemoveLearnSkill(ls.skillId)} className="text-slate-400 hover:text-red-500 p-1">
                  <Trash2 className="w-4 h-4" />
                </button>
              </div>
            ))}
          </div>
        </div>
      </div>

      {/* Complete Button */}
      <div className="text-center pt-4">
        <button
          onClick={handleCompleteOnboarding}
          disabled={saving}
          className="py-3.5 px-8 rounded-2xl bg-indigo-600 hover:bg-indigo-500 text-white font-bold text-sm shadow-lg transition-all flex items-center gap-2 mx-auto disabled:opacity-50"
        >
          {saving ? (
            <span>Saving Skills...</span>
          ) : (
            <>
              <span>Complete Setup & Enter Platform</span>
              <ArrowRight className="w-4 h-4" />
            </>
          )}
        </button>
      </div>
    </div>
  );
}
