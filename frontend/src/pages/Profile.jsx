import React, { useEffect, useState } from 'react';
import { useSelector, useDispatch } from 'react-redux';
import api from '../services/api';
import { fetchCurrentUser } from '../store/authSlice';
import { User, Sparkles, Plus, Trash2, Calendar, Star, Check, Award, BookOpen, Clock, Edit3, Save } from 'lucide-react';

export default function Profile() {
  const dispatch = useDispatch();
  const { user } = useSelector((state) => state.auth);
  const [profileData, setProfileData] = useState(null);
  const [userSkills, setUserSkills] = useState([]);
  const [allSkills, setAllSkills] = useState([]);
  const [availability, setAvailability] = useState([]);
  const [loading, setLoading] = useState(true);

  // Add Skill Form State
  const [selectedSkillId, setSelectedSkillId] = useState('');
  const [skillType, setSkillType] = useState('TEACH');
  const [proficiency, setProficiency] = useState('ADVANCED');

  // Add Availability Form State
  const [dayOfWeek, setDayOfWeek] = useState('MONDAY');
  const [startTime, setStartTime] = useState('09:00');
  const [endTime, setEndTime] = useState('17:00');
  const [editingSlotId, setEditingSlotId] = useState(null);

  // Edit Profile State
  const [editingProfile, setEditingProfile] = useState(false);
  const [editFullName, setEditFullName] = useState('');
  const [editHeadline, setEditHeadline] = useState('');
  const [editBio, setEditBio] = useState('');
  const [editTimezone, setEditTimezone] = useState('UTC');
  const [statusMsg, setStatusMsg] = useState(null);
  const [errorMsg, setErrorMsg] = useState(null);

  useEffect(() => {
    fetchProfileDetails();
  }, []);

  const fetchProfileDetails = async () => {
    setLoading(true);
    try {
      const [profRes, skillRes, allSkillsRes, availRes] = await Promise.all([
        api.get('/profiles/me'),
        api.get('/profiles/me/skills'),
        api.get('/skills'),
        api.get('/availability/my')
      ]);
      const prof = profRes.data.data;
      setProfileData(prof);
      setEditFullName(prof?.fullName || '');
      setEditHeadline(prof?.headline || '');
      setEditBio(prof?.bio || '');
      setEditTimezone(prof?.timezone || Intl.DateTimeFormat().resolvedOptions().timeZone || 'UTC');
      setUserSkills(skillRes.data.data || []);
      setAllSkills(allSkillsRes.data.data || []);
      setAvailability(availRes.data.data || []);
      if (allSkillsRes.data.data?.length > 0) {
        setSelectedSkillId(allSkillsRes.data.data[0].id);
      }
    } catch (err) {
      console.error('Failed to load profile details:', err);
    } finally {
      setLoading(false);
    }
  };

  const handleAddSkill = async (e) => {
    e.preventDefault();
    if (!selectedSkillId) return;
    try {
      await api.post('/profiles/me/skills', {
        skillId: selectedSkillId,
        skillType,
        proficiencyLevel: proficiency
      });
      fetchProfileDetails();
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to add skill');
    }
  };

  const handleRemoveSkill = async (id) => {
    try {
      await api.delete(`/profiles/me/skills/${id}`);
      setUserSkills(userSkills.filter(s => s.id !== id));
    } catch (err) {
      alert('Failed to remove skill');
    }
  };

  const handleSaveProfile = async (e) => {
    e.preventDefault();
    setErrorMsg(null);
    setStatusMsg(null);
    try {
      const res = await api.put('/profiles/me', {
        fullName: editFullName,
        headline: editHeadline,
        bio: editBio,
        timezone: editTimezone,
      });
      setProfileData(res.data.data);
      dispatch(fetchCurrentUser());
      setEditingProfile(false);
      setStatusMsg('Profile updated successfully.');
    } catch (err) {
      setErrorMsg(err.response?.data?.message || 'Failed to update profile');
    }
  };

  const handleAddAvailability = async (e) => {
    e.preventDefault();
    setErrorMsg(null);
    setStatusMsg(null);
    try {
      if (editingSlotId) {
        await api.put(`/availability/${editingSlotId}`, { dayOfWeek, startTime, endTime });
        setStatusMsg('Availability slot updated.');
        setEditingSlotId(null);
      } else {
        await api.post('/availability', { dayOfWeek, startTime, endTime });
        setStatusMsg('Availability slot added.');
      }
      fetchProfileDetails();
    } catch (err) {
      setErrorMsg(err.response?.data?.message || 'Failed to save availability');
    }
  };

  const handleStartEditSlot = (slot) => {
    setEditingSlotId(slot.id);
    setDayOfWeek(slot.dayOfWeek);
    setStartTime(slot.startTime.slice(0, 5));
    setEndTime(slot.endTime.slice(0, 5));
  };

  const handleRemoveAvailability = async (id) => {
    try {
      await api.delete(`/availability/${id}`);
      setAvailability(availability.filter(a => a.id !== id));
    } catch (err) {
      alert('Failed to remove slot');
    }
  };

  if (loading) {
    return <div className="max-w-7xl mx-auto p-8 text-center text-slate-400">Loading profile data...</div>;
  }

  const teachSkills = userSkills.filter(s => s.skillType === 'TEACH');
  const learnSkills = userSkills.filter(s => s.skillType === 'LEARN');

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-8">
      {/* Profile Overview Header */}
      <div className="theme-card p-8 rounded-3xl relative overflow-hidden">
        <div className="flex flex-col md:flex-row items-start md:items-center gap-6">
          <div className="w-20 h-20 rounded-3xl bg-gradient-to-tr from-indigo-600 via-purple-600 to-pink-500 text-white flex items-center justify-center font-bold text-3xl shadow-xl">
            {profileData?.fullName?.charAt(0) || 'U'}
          </div>
          <div className="space-y-1 flex-1">
            <div className="flex items-center gap-3">
              <h1 className="text-2xl font-extrabold text-slate-900 dark:text-slate-100">{profileData?.fullName}</h1>
              <span className="text-xs font-semibold bg-indigo-50 dark:bg-indigo-500/10 text-indigo-700 dark:text-indigo-300 border border-indigo-200 dark:border-indigo-500/20 px-2.5 py-0.5 rounded-full">
                Active Mentor & Learner
              </span>
              <button
                onClick={() => setEditingProfile(!editingProfile)}
                className="text-xs font-semibold text-indigo-600 dark:text-indigo-400 hover:underline flex items-center gap-1"
              >
                <Edit3 className="w-3.5 h-3.5" /> {editingProfile ? 'Cancel Edit' : 'Edit Profile'}
              </button>
            </div>
            <p className="text-sm font-medium text-slate-600 dark:text-slate-300">{profileData?.headline || 'Skill Ledger User'}</p>
            <p className="text-xs text-slate-500 dark:text-slate-400">{profileData?.email} • Timezone: <strong>{profileData?.timezone || 'UTC'}</strong></p>
            {profileData?.bio && <p className="text-xs text-slate-600 dark:text-slate-400 pt-1">{profileData.bio}</p>}
          </div>

          {/* Rating summary */}
          <div className="bg-slate-50 dark:bg-slate-900/80 p-4 rounded-2xl border border-slate-200 dark:border-slate-800 text-right space-y-1">
            <span className="text-[10px] text-slate-500 dark:text-slate-400 uppercase font-mono font-bold">Mentor Score</span>
            <div className="flex items-center justify-end gap-1 text-amber-500 font-bold text-lg">
              <Star className="w-5 h-5 fill-amber-500" />
              <span>{profileData?.ratingAverage?.toFixed(1) || '5.0'}</span>
            </div>
            <span className="text-[11px] text-slate-500 dark:text-slate-400 block">({profileData?.totalReviews || 0} reviews)</span>
          </div>
        </div>

        {statusMsg && (
          <div className="mt-4 p-3 rounded-xl bg-emerald-50 dark:bg-emerald-500/10 border border-emerald-200 dark:border-emerald-500/30 text-emerald-700 dark:text-emerald-300 text-xs">
            {statusMsg}
          </div>
        )}
        {errorMsg && (
          <div className="mt-4 p-3 rounded-xl bg-red-50 dark:bg-red-500/10 border border-red-200 dark:border-red-500/30 text-red-600 dark:text-red-300 text-xs">
            {errorMsg}
          </div>
        )}

        {editingProfile && (
          <form onSubmit={handleSaveProfile} className="mt-6 pt-6 border-t border-slate-200 dark:border-slate-800 grid grid-cols-1 md:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-semibold mb-1">Full Name</label>
              <input
                type="text"
                required
                minLength={2}
                value={editFullName}
                onChange={(e) => setEditFullName(e.target.value)}
                className="w-full px-3 py-2 rounded-xl theme-input text-xs"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold mb-1">Timezone</label>
              <select
                value={editTimezone}
                onChange={(e) => setEditTimezone(e.target.value)}
                className="w-full px-3 py-2 rounded-xl theme-input text-xs font-semibold"
              >
                {['UTC', 'America/New_York', 'America/Chicago', 'America/Los_Angeles', 'Europe/London', 'Europe/Berlin', 'Asia/Kolkata', 'Asia/Tokyo', 'Asia/Singapore', 'Australia/Sydney'].map((tz) => (
                  <option key={tz} value={tz}>{tz}</option>
                ))}
              </select>
            </div>
            <div className="md:col-span-2">
              <label className="block text-xs font-semibold mb-1">Headline</label>
              <input
                type="text"
                value={editHeadline}
                onChange={(e) => setEditHeadline(e.target.value)}
                className="w-full px-3 py-2 rounded-xl theme-input text-xs"
              />
            </div>
            <div className="md:col-span-2">
              <label className="block text-xs font-semibold mb-1">Bio</label>
              <textarea
                rows={2}
                value={editBio}
                onChange={(e) => setEditBio(e.target.value)}
                className="w-full px-3 py-2 rounded-xl theme-input text-xs"
              />
            </div>
            <div className="md:col-span-2 flex justify-end">
              <button type="submit" className="px-5 py-2 rounded-xl bg-indigo-600 hover:bg-indigo-500 text-white text-xs font-bold flex items-center gap-1.5">
                <Save className="w-3.5 h-3.5" /> Save Profile Changes
              </button>
            </div>
          </form>
        )}
      </div>

      {/* Skills Section */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-8">
        {/* Teaching Skills */}
        <div className="theme-card p-6 rounded-2xl space-y-6">
          <div className="flex items-center justify-between border-b border-slate-200 dark:border-slate-800 pb-4">
            <h2 className="text-lg font-bold text-slate-900 dark:text-slate-100 flex items-center gap-2">
              <Award className="w-5 h-5 text-indigo-600 dark:text-indigo-400" /> Skills I Teach
            </h2>
            <span className="text-xs text-slate-500 dark:text-slate-400">({teachSkills.length})</span>
          </div>

          <div className="space-y-3">
            {teachSkills.length === 0 ? (
              <p className="text-xs text-slate-500 italic">No teaching skills added yet.</p>
            ) : (
              teachSkills.map((ts) => (
                <div key={ts.id} className="flex items-center justify-between bg-slate-50 dark:bg-slate-900/60 p-3 rounded-xl border border-slate-200 dark:border-slate-800">
                  <div>
                    <h4 className="font-semibold text-xs text-slate-800 dark:text-slate-200">{ts.skill.name}</h4>
                    <span className="text-[10px] text-indigo-600 dark:text-indigo-400 font-mono font-bold">{ts.proficiencyLevel}</span>
                  </div>
                  <button
                    onClick={() => handleRemoveSkill(ts.id)}
                    className="text-slate-400 hover:text-red-500 p-1 transition-colors"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              ))
            )}
          </div>
        </div>

        {/* Learning Skills */}
        <div className="theme-card p-6 rounded-2xl space-y-6">
          <div className="flex items-center justify-between border-b border-slate-200 dark:border-slate-800 pb-4">
            <h2 className="text-lg font-bold text-slate-900 dark:text-slate-100 flex items-center gap-2">
              <BookOpen className="w-5 h-5 text-purple-600 dark:text-purple-400" /> Skills I Want to Learn
            </h2>
            <span className="text-xs text-slate-500 dark:text-slate-400">({learnSkills.length})</span>
          </div>

          <div className="space-y-3">
            {learnSkills.length === 0 ? (
              <p className="text-xs text-slate-500 italic">No learning skills added yet.</p>
            ) : (
              learnSkills.map((ls) => (
                <div key={ls.id} className="flex items-center justify-between bg-slate-50 dark:bg-slate-900/60 p-3 rounded-xl border border-slate-200 dark:border-slate-800">
                  <div>
                    <h4 className="font-semibold text-xs text-slate-800 dark:text-slate-200">{ls.skill.name}</h4>
                    <span className="text-[10px] text-purple-600 dark:text-purple-400 font-mono font-bold">{ls.proficiencyLevel}</span>
                  </div>
                  <button
                    onClick={() => handleRemoveSkill(ls.id)}
                    className="text-slate-400 hover:text-red-500 p-1 transition-colors"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              ))
            )}
          </div>
        </div>

        {statusMsg && (
          <div className="mt-4 p-3 rounded-xl bg-emerald-50 dark:bg-emerald-500/10 border border-emerald-200 dark:border-emerald-500/30 text-emerald-700 dark:text-emerald-300 text-xs">
            {statusMsg}
          </div>
        )}
        {errorMsg && (
          <div className="mt-4 p-3 rounded-xl bg-red-50 dark:bg-red-500/10 border border-red-200 dark:border-red-500/30 text-red-600 dark:text-red-300 text-xs">
            {errorMsg}
          </div>
        )}

        {editingProfile && (
          <form onSubmit={handleSaveProfile} className="mt-6 pt-6 border-t border-slate-200 dark:border-slate-800 grid grid-cols-1 md:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-semibold mb-1">Full Name</label>
              <input
                type="text"
                required
                minLength={2}
                value={editFullName}
                onChange={(e) => setEditFullName(e.target.value)}
                className="w-full px-3 py-2 rounded-xl theme-input text-xs"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold mb-1">Timezone</label>
              <select
                value={editTimezone}
                onChange={(e) => setEditTimezone(e.target.value)}
                className="w-full px-3 py-2 rounded-xl theme-input text-xs font-semibold"
              >
                {['UTC', 'America/New_York', 'America/Chicago', 'America/Los_Angeles', 'Europe/London', 'Europe/Berlin', 'Asia/Kolkata', 'Asia/Tokyo', 'Asia/Singapore', 'Australia/Sydney'].map((tz) => (
                  <option key={tz} value={tz}>{tz}</option>
                ))}
              </select>
            </div>
            <div className="md:col-span-2">
              <label className="block text-xs font-semibold mb-1">Headline</label>
              <input
                type="text"
                value={editHeadline}
                onChange={(e) => setEditHeadline(e.target.value)}
                className="w-full px-3 py-2 rounded-xl theme-input text-xs"
              />
            </div>
            <div className="md:col-span-2">
              <label className="block text-xs font-semibold mb-1">Bio</label>
              <textarea
                rows={2}
                value={editBio}
                onChange={(e) => setEditBio(e.target.value)}
                className="w-full px-3 py-2 rounded-xl theme-input text-xs"
              />
            </div>
            <div className="md:col-span-2 flex justify-end">
              <button type="submit" className="px-5 py-2 rounded-xl bg-indigo-600 hover:bg-indigo-500 text-white text-xs font-bold flex items-center gap-1.5">
                <Save className="w-3.5 h-3.5" /> Save Profile Changes
              </button>
            </div>
          </form>
        )}
      </div>

      {/* Add New Skill Form */}
      <div className="theme-card p-6 rounded-2xl space-y-4">
        <h3 className="text-sm font-bold text-slate-900 dark:text-slate-100 flex items-center gap-2">
          <Plus className="w-4 h-4 text-indigo-600 dark:text-indigo-400" /> Add New Skill to Profile
        </h3>
        <form onSubmit={handleAddSkill} className="grid grid-cols-1 md:grid-cols-4 gap-4">
          <div>
            <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Select Skill</label>
            <select
              value={selectedSkillId}
              onChange={(e) => setSelectedSkillId(e.target.value)}
              className="w-full px-3 py-2 rounded-xl theme-input text-slate-900 dark:text-slate-100 text-xs focus:outline-none font-semibold"
            >
              {allSkills.map((s) => (
                <option key={s.id} value={s.id} className="bg-white dark:bg-slate-800 text-slate-900 dark:text-slate-100">
                  {s.name} ({s.category?.name})
                </option>
              ))}
            </select>
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Role Type</label>
            <select
              value={skillType}
              onChange={(e) => setSkillType(e.target.value)}
              className="w-full px-3 py-2 rounded-xl theme-input text-slate-900 dark:text-slate-100 text-xs focus:outline-none font-semibold"
            >
              <option value="TEACH" className="bg-white dark:bg-slate-800 text-slate-900 dark:text-slate-100">Teach (Offer Mentorship)</option>
              <option value="LEARN" className="bg-white dark:bg-slate-800 text-slate-900 dark:text-slate-100">Learn (Seek Mentorship)</option>
            </select>
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Proficiency Level</label>
            <select
              value={proficiency}
              onChange={(e) => setProficiency(e.target.value)}
              className="w-full px-3 py-2 rounded-xl theme-input text-slate-900 dark:text-slate-100 text-xs focus:outline-none font-semibold"
            >
              <option value="EXPERT" className="bg-white dark:bg-slate-800 text-slate-900 dark:text-slate-100">Expert</option>
              <option value="ADVANCED" className="bg-white dark:bg-slate-800 text-slate-900 dark:text-slate-100">Advanced</option>
              <option value="INTERMEDIATE" className="bg-white dark:bg-slate-800 text-slate-900 dark:text-slate-100">Intermediate</option>
              <option value="BEGINNER" className="bg-white dark:bg-slate-800 text-slate-900 dark:text-slate-100">Beginner</option>
            </select>
          </div>

          <div className="flex items-end">
            <button
              type="submit"
              className="w-full py-2.5 px-4 rounded-xl bg-indigo-600 hover:bg-indigo-500 text-white text-xs font-bold shadow-md transition-colors"
            >
              Add Skill
            </button>
          </div>
        </form>
      </div>

      {/* Availability Management */}
      <div className="theme-card p-6 rounded-2xl space-y-4">
        <div className="flex items-center justify-between border-b border-slate-200 dark:border-slate-800 pb-4">
          <h3 className="text-base font-bold text-slate-900 dark:text-slate-100 flex items-center gap-2">
            <Clock className="w-5 h-5 text-indigo-600 dark:text-indigo-400" /> Weekly Availability Schedule
          </h3>
          <span className="text-xs text-slate-500 dark:text-slate-400">Used by ACSE to lock time slots</span>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
          {availability.map((slot) => (
            <div key={slot.id} className="flex items-center justify-between bg-slate-50 dark:bg-slate-900/60 p-3 rounded-xl border border-slate-200 dark:border-slate-800">
              <div className="text-xs">
                <span className="font-bold text-indigo-600 dark:text-indigo-400 block">{slot.dayOfWeek}</span>
                <span className="text-slate-500 dark:text-slate-400 font-mono text-[11px]">{slot.startTime} - {slot.endTime}</span>
              </div>
              <div className="flex items-center gap-1">
                <button
                  type="button"
                  onClick={() => handleStartEditSlot(slot)}
                  className="text-slate-400 hover:text-indigo-500 p-1 transition-colors"
                  title="Edit slot"
                >
                  <Edit3 className="w-4 h-4" />
                </button>
                <button
                  type="button"
                  onClick={() => handleRemoveAvailability(slot.id)}
                  className="text-slate-400 hover:text-red-500 p-1 transition-colors"
                  title="Remove slot"
                >
                  <Trash2 className="w-4 h-4" />
                </button>
              </div>
            </div>
          ))}
        </div>

        <form onSubmit={handleAddAvailability} className="grid grid-cols-1 md:grid-cols-4 gap-3 pt-2">
          <div>
            <select
              value={dayOfWeek}
              onChange={(e) => setDayOfWeek(e.target.value)}
              className="w-full px-3 py-2 rounded-xl theme-input text-slate-900 dark:text-slate-100 text-xs focus:outline-none font-semibold"
            >
              {['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'].map((d) => (
                <option key={d} value={d} className="bg-white dark:bg-slate-800 text-slate-900 dark:text-slate-100">{d}</option>
              ))}
            </select>
          </div>
          <div>
            <input
              type="time"
              value={startTime}
              onChange={(e) => setStartTime(e.target.value)}
              className="w-full px-3 py-2 rounded-xl theme-input text-slate-900 dark:text-slate-100 text-xs focus:outline-none font-semibold"
            />
          </div>
          <div>
            <input
              type="time"
              value={endTime}
              onChange={(e) => setEndTime(e.target.value)}
              className="w-full px-3 py-2 rounded-xl theme-input text-slate-900 dark:text-slate-100 text-xs focus:outline-none font-semibold"
            />
          </div>
          <div className="flex items-center gap-2">
            <button
              type="submit"
              className="flex-1 py-2 px-4 rounded-xl bg-indigo-600 hover:bg-indigo-500 text-white text-xs font-bold transition-colors shadow-md"
            >
              {editingSlotId ? 'Update Slot' : 'Add Slot'}
            </button>
            {editingSlotId && (
              <button
                type="button"
                onClick={() => setEditingSlotId(null)}
                className="py-2 px-3 rounded-xl bg-slate-100 dark:bg-slate-800 text-xs font-semibold"
              >
                Cancel
              </button>
            )}
          </div>
        </form>
      </div>
    </div>
  );
}
